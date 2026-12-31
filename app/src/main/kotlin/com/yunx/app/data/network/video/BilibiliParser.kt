/*
 * YunX (云析) - A network drive share-link parser and high-speed downloader for Android.
 * Copyright (C) 2026 CYQawa
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.yunx.app.data.network.video

import com.yunx.app.data.download.DownloadPathPolicy
import org.json.JSONObject

/**
 * 哔哩哔哩视频解析：已登录取 **DASH 全档位**（每档画质/音质各一条可选），未登录退回单文件低清。
 *
 * 数据来源（都是公开的 web 接口，未登录也能用）：
 * 1. `x/web-interface/view` 取 bvid/aid/cid/标题/作者/封面/时长；
 * 2. 已登录：`x/player/playurl?fnval=4048&qn=120` 取 **DASH** —— 音视频分离的两路流，
 *    下载时由 `DashMuxer` 本地合轨（不重编码）。`video[]` / `audio[]` 一次就把所有可用档位都返回，
 *    所以这里**把每档都列成一条媒体**让用户挑（见 `dashMedias`），默认第一条是最高画质 + 最高音质；
 * 3. 未登录：`x/player/playurl?fnval=1&platform=html5&high_quality=1` 取**单文件** `durl[0]`，
 *    能直接下载播放，代价是清晰度偏低（且匿名只有一档，没有可选项）。
 *
 * ★ 已知限制：
 * - 只解析**第一个分P**（多 P 视频后续可按 `pages[]` 展开）；
 * - 番剧/课程（`bangumi/play`、`cheese/play`）不在识别范围内，需要完全不同的接口与登录态；
 * - 若 B 站把 `playurl` 也改成必须 WBI 签名，此接口需要换成带签名版本（见 Agent.md 的 TODO）。
 */
object BilibiliParser : VideoParser {

    override val platform: VideoPlatform = VideoPlatform.BILIBILI

    private const val VIEW_URL = "https://api.bilibili.com/x/web-interface/view"
    private const val PLAY_URL = "https://api.bilibili.com/x/player/playurl"
    private const val NAV_URL = "https://api.bilibili.com/x/web-interface/nav"

    /** 页面/接口请求头：Referer 必须是 bilibili.com，否则会被风控挡 */
    private fun apiHeaders(cookie: String): Map<String, String> = buildMap {
        put("User-Agent", VideoHttp.UA_CHROME)
        put("Referer", "https://www.bilibili.com/")
        if (cookie.isNotBlank()) put("Cookie", cookie)
    }

    /**
     * 下载直链的请求头。
     *
     * ★ 必须带 `Referer`：B 站 CDN（upos-*.bilivideo.com）会校验来源，缺了直接 403；
     *   带 Cookie 则是为了让登录用户拿到更高清晰度（未登录会退到最低档）。
     */
    private fun mediaHeaders(cookie: String): Map<String, String> = buildMap {
        put("User-Agent", VideoHttp.UA_CHROME)
        put("Referer", "https://www.bilibili.com/")
        if (cookie.isNotBlank()) put("Cookie", cookie)
    }

    /**
     * 登录态校验：`nav` 接口顺带返回用户名，可以直接作为昵称存下来。
     *
     * ★ `isLogin` 是 JSON 布尔值（`"isLogin":true`），必须用 `optBoolean` 读：
     *   Android 的 org.json 不会把 Boolean 转成 int，`optInt("isLogin")` 恒得 0，
     *   会让所有合法 Cookie 都被判「校验不通过」（网页登录与手动填写一起失败）。
     */
    override suspend fun validateCookie(cookie: String): String? {
        if (cookie.isBlank()) return null
        val json = runCatching { VideoHttp.getJson(NAV_URL, apiHeaders(cookie), "B站登录态校验") }.getOrNull()
            ?: return null
        val data = json.optJSONObject("data") ?: return null
        if (!data.optBoolean("isLogin")) return null
        return data.optString("uname")
    }

    override suspend fun parse(link: DetectedVideoLink, cookie: String): VideoParseResult {
        val viewUrl = if (link.id.startsWith("BV", ignoreCase = true)) {
            "$VIEW_URL?bvid=${link.id}"
        } else {
            "$VIEW_URL?aid=${link.id.removePrefix("av")}"
        }
        val view = VideoHttp.getJson(viewUrl, apiHeaders(cookie), "B站视频信息")
        if (view.optInt("code") != 0) {
            throw VideoParseException(
                VideoParseErrorKind.NOT_FOUND,
                "B站视频信息接口返回 code=${view.optInt("code")} msg=${view.optString("message")}"
            )
        }
        val data = view.optJSONObject("data")
            ?: throw VideoParseException(VideoParseErrorKind.UNKNOWN, "B站视频信息缺少 data 字段")

        val bvid = data.optString("bvid")
        val cid = data.optJSONArray("pages")?.optJSONObject(0)?.optLong("cid") ?: data.optLong("cid")
        if (bvid.isBlank() || cid <= 0L) {
            throw VideoParseException(VideoParseErrorKind.UNKNOWN, "B站视频信息缺少 bvid/cid")
        }

        val title = data.optString("title")
        val fileBase = fileNameBase(title, "bilibili_$bvid")

        // ① 已登录才试 DASH 高清：音视频分离的两路流，下载时由 DashMuxer 合轨。
        //    ★ 未登录不试：匿名拿到的 DASH 往往也是最低清，不值得为它引入更长、更易失败的合轨链路。
        //    ★ DASH 一次会把**所有可用档位**都下发（video[] / audio[]），所以顺手把它们全列出来，
        //      让用户在结果页自己挑画质/音质（见 dashMedias）；默认档仍是最高画质 + 最高音质。
        if (cookie.isNotBlank()) {
            dashTracks(bvid, cid, cookie)?.let { tracks ->
                dashMedias(tracks, fileBase, cookie).takeIf { it.isNotEmpty() }?.let { medias ->
                    return buildResult(data = data, bvid = bvid, medias = medias)
                }
            }
        }

        // ② 退回单文件 durl（未登录 / DASH 不可用）：能直接下载播放，代价是清晰度偏低
        val play = VideoHttp.getJson(
            "$PLAY_URL?bvid=$bvid&cid=$cid&qn=80&fnval=1&fnver=0&fourk=1&platform=html5&high_quality=1",
            apiHeaders(cookie),
            "B站取直链"
        )
        val playData = play.optJSONObject("data")
        val durl = playData?.optJSONArray("durl")
        if (durl == null || durl.length() == 0) {
            throw VideoParseException(
                VideoParseErrorKind.UNSUPPORTED,
                "B站既未返回单文件直链、也未返回可合轨的分轨流" +
                    "（code=${play.optInt("code")} msg=${play.optString("message")}）：该视频可能是番剧/付费内容"
            )
        }
        val first = durl.optJSONObject(0)
            ?: throw VideoParseException(VideoParseErrorKind.UNKNOWN, "B站 durl 为空")
        val url = first.optString("url")
        if (url.isBlank()) {
            throw VideoParseException(VideoParseErrorKind.BLOCKED, "B站直链为空（可能需要登录或已被风控）")
        }

        return buildResult(
            data = data,
            bvid = bvid,
            medias = listOf(
                VideoMedia(
                    url = httpsUrl(url),
                    kind = VideoMediaKind.VIDEO,
                    fileName = "$fileBase.mp4",
                    size = first.optLong("size", -1L),
                    headers = mediaHeaders(cookie),
                    quality = qualityLabel(playData.optInt("quality"))
                )
            )
        )
    }

    /** 组装解析结果（DASH 与单文件两条路径共用，避免字段各写一遍） */
    private fun buildResult(data: JSONObject, bvid: String, medias: List<VideoMedia>): VideoParseResult =
        VideoParseResult(
            platform = platform,
            title = data.optString("title"),
            author = data.optJSONObject("owner")?.optString("name").orEmpty(),
            avatar = data.optJSONObject("owner")?.optString("face").orEmpty(),
            cover = httpsUrl(data.optString("pic")),
            text = data.optString("desc"),
            timestampSeconds = data.optLong("pubdate"),
            url = "https://www.bilibili.com/video/$bvid",
            medias = medias
        )

    /** DASH 里的一条轨道：直链 + 画质/音质编号（`id`）+ 编码（`codecid`）+ 体积（通常不给，-1） */
    private data class DashTrack(val url: String, val quality: Int, val codec: Int, val size: Long)

    /** DASH 一次下发的全部轨道：视频轨若干、音轨若干 */
    private data class DashTracks(val videos: List<DashTrack>, val audios: List<DashTrack>)

    /**
     * 把 DASH 的两组轨道拆成结果页的媒体列表：**每档画质一条、每档音质一条**。
     *
     * ★ 为什么要这么列（而不是只给最高档）：`playurl` 一次就把所有可用档位都返回了，
     *   以前只取 `maxBy(id)` 一路，等于把「选画质」这个能力白白丢掉；现在全部列出来，
     *   用户点哪条就下哪条 —— 无需再发第二次请求，也不会因为二次请求换了 `qn` 而拿到失效直链。
     * ★ 同画质号可能同时下发 AVC / HEVC / AV1 三路：只保留**兼容性最好**的那路（AVC 优先），
     *   否则同一档会出现三条一模一样的「1080P」，还都是不同编码。
     * ★ 只有第一条视频是**默认档**（`isAlternateVariant = false`），其余档与全部音频行都标成备用项：
     *   「全部下载」只下默认档，不会一次把 5 个画质都下一遍（见 `VideoParseResult.primaryMedias`）。
     * ★ 每条视频档都挂**最高音轨**：挑 720P 下载时不该配出一条低码率音轨。
     * ★ 音频行是 `VideoMediaKind.AUDIO` + `.m4a` 文件名：点它的「下载」就是把该档音轨单独存下来，
     *   与行内「仅下载音频」产物形态一致（那条固定取最高音轨）。
     */
    private fun dashMedias(tracks: DashTracks, fileBase: String, cookie: String): List<VideoMedia> {
        val headers = mediaHeaders(cookie)
        val bestAudio = tracks.audios.maxByOrNull { it.quality } ?: return emptyList()
        val medias = mutableListOf<VideoMedia>()
        tracks.videos
            .groupBy { it.quality }
            .mapNotNull { (_, sameQuality) -> sameQuality.minByOrNull { codecRank(it.codec) } }
            .sortedByDescending { it.quality }
            .forEachIndexed { index, track ->
                val primary = index == 0
                val label = qualityLabel(track.quality)
                val codec = codecLabel(track.codec)
                medias += VideoMedia(
                    url = track.url,
                    kind = VideoMediaKind.VIDEO,
                    // 默认档沿用「作品名.mp4」；备用档带画质后缀，否则同作品下两档会互相覆盖
                    fileName = if (primary) "$fileBase.mp4" else "${fileBase}_$label.mp4",
                    size = track.size,
                    headers = headers,
                    quality = if (codec.isBlank()) "$label（分轨，下载后合轨）" else "$label · $codec（分轨，下载后合轨）",
                    audioUrl = bestAudio.url,
                    audioHeaders = headers,
                    isAlternateVariant = !primary
                )
            }
        tracks.audios
            .groupBy { it.quality }
            .mapNotNull { (_, sameQuality) -> sameQuality.minByOrNull { codecRank(it.codec) } }
            .sortedByDescending { it.quality }
            .forEach { track ->
                val label = audioQualityLabel(track.quality)
                medias += VideoMedia(
                    url = track.url,
                    kind = VideoMediaKind.AUDIO,
                    fileName = "${fileBase}_音频_$label.m4a",
                    size = track.size,
                    headers = headers,
                    quality = label,
                    isAlternateVariant = true
                )
            }
        return medias
    }

    /**
     * 取 DASH 的**全部**轨道（不再只挑最高那路，见 `dashMedias`）。
     *
     * ★ `fnval=4048` 是「DASH + HDR + 4K + 杜比」的组合位；`qn=120` 表示「能给多高给多高」，
     *   实际返回哪几档由账号权限与版权决定。任何一步不对（没有 dash 字段、任一轨缺）
     *   都返回 null，由调用方退回单文件路径 —— 宁可低清可用，也不要在这里抛错。
     */
    private suspend fun dashTracks(bvid: String, cid: Long, cookie: String): DashTracks? {
        val json = runCatching {
            VideoHttp.getJson(
                "$PLAY_URL?bvid=$bvid&cid=$cid&qn=120&fnval=4048&fnver=0&fourk=1",
                apiHeaders(cookie),
                "B站取 DASH 直链"
            )
        }.getOrNull() ?: return null
        val dash = json.optJSONObject("data")?.optJSONObject("dash") ?: return null
        val videos = dash.optJSONArray("video") ?: return null
        val audios = dash.optJSONArray("audio") ?: return null

        fun read(array: org.json.JSONArray): List<DashTrack> =
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val url = item.dashUrl() ?: return@mapNotNull null
                DashTrack(
                    url = url,
                    quality = item.optInt("id"),
                    codec = item.optInt("codecid"),
                    size = item.optLong("size", -1L)
                )
            }

        val videoTracks = read(videos)
        val audioTracks = read(audios)
        if (videoTracks.isEmpty() || audioTracks.isEmpty()) return null
        return DashTracks(videos = videoTracks, audios = audioTracks)
    }

    /** 编码优先级：AVC(7) 兼容性最好 → HEVC(12) → AV1(13)；未知编码排最后 */
    private fun codecRank(codec: Int): Int = when (codec) {
        7 -> 0
        12 -> 1
        13 -> 2
        else -> 3
    }

    /** `codecid` → 展示文案（只有这三种会被 B 站用到） */
    private fun codecLabel(codec: Int): String = when (codec) {
        7 -> "AVC"
        12 -> "HEVC"
        13 -> "AV1"
        else -> ""
    }

    private fun JSONObject.dashUrl(): String? =
        (optString("baseUrl").takeIf { it.isNotBlank() } ?: optString("base_url"))
            .takeIf { it.isNotBlank() && it != "null" }
            ?.let { httpsUrl(it) }

    /** B站清晰度编号 → 展示文案（只列常见的几档，其余原样显示编号） */
    private fun qualityLabel(qn: Int): String = when (qn) {
        6, 7 -> "240P"
        16 -> "360P"
        32 -> "480P"
        64 -> "720P"
        74 -> "720P60"
        80 -> "1080P"
        112 -> "1080P+"
        116 -> "1080P60"
        120 -> "4K"
        125 -> "HDR"
        126 -> "杜比视界"
        127 -> "8K"
        else -> if (qn > 0) "画质 $qn" else ""
    }

    /** B站音质编号 → 展示文案（30216/30232/30280 是常规三档，30250/30251 要大会员） */
    private fun audioQualityLabel(id: Int): String = when (id) {
        30216 -> "64K"
        30232 -> "132K"
        30280 -> "192K"
        30250 -> "杜比全景"
        30251 -> "无损"
        else -> if (id > 0) "音质 $id" else "原轨"
    }

    /** 接口偶尔给 `//` 开头的协议相对地址 */
    private fun httpsUrl(url: String): String = when {
        url.isBlank() -> ""
        url.startsWith("//") -> "https:$url"
        else -> url
    }

    /** 文件名：标题清洗后截断，标题为空时用兜底名 */
    private fun fileNameBase(title: String, fallback: String): String {
        val cleaned = DownloadPathPolicy.sanitizeName(title).take(80)
        return cleaned.ifBlank { fallback }
    }
}
