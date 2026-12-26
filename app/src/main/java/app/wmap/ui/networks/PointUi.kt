package app.wmap.ui.networks

import app.wmap.data.KnownPoint
import app.wmap.wifi.Bssid
import app.wmap.wifi.Ssid
import app.wmap.wifi.scan.AccessPoint
import app.wmap.wifi.scan.WifiConnection
import app.wmap.wifi.scan.groupBySsid
import app.wmap.wifi.scan.likelySameRouter

data class PointUi(
    val point: AccessPoint,
    val name: String? = null,
    val isWorking: Boolean = false,
    /** Name or address of another point that is probably a radio of the same router. */
    val sameRouterAs: String? = null,
) {
    val canConnect: Boolean get() = !point.ssid.isHidden && point.security.isSupported
}

data class PointGroupUi(val ssid: Ssid, val points: List<PointUi>)

data class PointListUi(
    val current: PointUi? = null,
    val groups: List<PointGroupUi> = emptyList(),
)

/** The current point is shown on its own, so it is left out of its group. */
fun buildPointList(
    scanned: List<AccessPoint>,
    connection: WifiConnection?,
    known: List<KnownPoint>,
): PointListUi {
    val knownByBssid = known.associateBy { it.bssid }
    val currentPoint = connection?.let { active ->
        scanned.find { it.bssid == active.point.bssid }
            ?.copy(rssiDbm = active.point.rssiDbm, seenAtElapsedMs = active.point.seenAtElapsedMs)
            ?: active.point
    }
    val all = listOfNotNull(currentPoint) + scanned.filter { it.bssid != currentPoint?.bssid }
    // Named points first: "same router as «Робочий»" says more than an address.
    val references: List<Pair<Bssid, String?>> =
        known.mapNotNull { point -> point.parseBssid()?.let { it to point.name } } +
            all.map { it.bssid to null }

    fun ui(point: AccessPoint): PointUi {
        val saved = knownByBssid[point.bssid.value]
        val twin = references.find { (bssid, _) -> likelySameRouter(point.bssid, bssid) }
        return PointUi(
            point = point,
            name = saved?.name,
            isWorking = saved?.isWorking == true,
            sameRouterAs = twin?.let { (bssid, name) ->
                name?.let { "«$it»" } ?: "…${bssid.value.takeLast(5)}"
            }.takeIf { saved == null },
        )
    }
    return PointListUi(
        current = currentPoint?.let(::ui),
        groups = all.drop(if (currentPoint == null) 0 else 1).groupBySsid()
            .map { group -> PointGroupUi(group.ssid, group.points.map(::ui)) },
    )
}
