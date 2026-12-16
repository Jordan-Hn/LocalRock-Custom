package com.kodraliu.localrock.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The app's one icon set: thin outlines from Tabler Icons 3.31 (MIT, © Paweł Kuna), under the names Material
 * gives its icons so a screen says what it means and not which drawing it gets.
 */
object Icons {
    object Filled {
        val Add: ImageVector by lazy { outline("plus", "M12 5l0 14", "M5 12l14 0") }
        val Air: ImageVector by lazy { outline("wind", "M5 8h8.5a2.5 2.5 0 1 0 -2.34 -3.24", "M3 12h15.5a2.5 2.5 0 1 1 -2.34 3.24", "M4 16h5.5a2.5 2.5 0 1 1 -2.34 3.24") }
        val ArrowDropDown: ImageVector by lazy { outline("chevron-down", "M6 9l6 6l6 -6") }
        val AutoAwesome: ImageVector by lazy { outline("sparkles", "M16 18a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2zm0 -12a2 2 0 0 1 2 2a2 2 0 0 1 2 -2a2 2 0 0 1 -2 -2a2 2 0 0 1 -2 2zm-7 12a6 6 0 0 1 6 -6a6 6 0 0 1 -6 -6a6 6 0 0 1 -6 6a6 6 0 0 1 6 6z") }
        val Autorenew: ImageVector by lazy { outline("rotate", "M19.95 11a8 8 0 1 0 -.5 4m.5 5v-5h-5") }
        val Bathtub: ImageVector by lazy { outline("bath", "M4 12h16a1 1 0 0 1 1 1v3a4 4 0 0 1 -4 4h-10a4 4 0 0 1 -4 -4v-3a1 1 0 0 1 1 -1z", "M6 12v-7a2 2 0 0 1 2 -2h3v2.25", "M4 21l1 -1.5", "M20 21l-1 -1.5") }
        val Bed: ImageVector by lazy { outline("bed", "M7 9m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M22 17v-3h-20", "M2 8v9", "M12 14h10v-2a3 3 0 0 0 -3 -3h-7v5z") }
        val Bedtime: ImageVector by lazy { outline("moon", "M12 3c.132 0 .263 0 .393 0a7.5 7.5 0 0 0 7.92 12.446a9 9 0 1 1 -8.313 -12.454z") }
        val Block: ImageVector by lazy { outline("ban", "M12 12m-9 0a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M5.7 5.7l12.6 12.6") }
        val Bolt: ImageVector by lazy { outline("bolt", "M13 3l0 7l6 0l-8 11l0 -7l-6 0l8 -11") }
        val Book: ImageVector by lazy { outline("book", "M3 19a9 9 0 0 1 9 0a9 9 0 0 1 9 0", "M3 6a9 9 0 0 1 9 0a9 9 0 0 1 9 0", "M3 6l0 13", "M12 6l0 13", "M21 6l0 13") }
        val Bottle: ImageVector by lazy { outline("bottle", "M10 5h4v-2a1 1 0 0 0 -1 -1h-2a1 1 0 0 0 -1 1v2z", "M14 3.5c0 1.626 .507 3.212 1.45 4.537l.05 .07a8.093 8.093 0 0 1 1.5 4.694v6.199a2 2 0 0 1 -2 2h-6a2 2 0 0 1 -2 -2v-6.2c0 -1.682 .524 -3.322 1.5 -4.693l.05 -.07a7.823 7.823 0 0 0 1.45 -4.537", "M7 14.803a2.4 2.4 0 0 0 1 -.803a2.4 2.4 0 0 1 2 -1a2.4 2.4 0 0 1 2 1a2.4 2.4 0 0 0 2 1a2.4 2.4 0 0 0 2 -1a2.4 2.4 0 0 1 1 -.805") }
        val Bucket: ImageVector by lazy { outline("bucket-droplet", "M5 16l1.465 1.638a2 2 0 1 1 -3.015 .099l1.55 -1.737z", "M13.737 9.737c2.299 -2.3 3.23 -5.095 2.081 -6.245c-1.15 -1.15 -3.945 -.217 -6.244 2.082c-2.3 2.299 -3.231 5.095 -2.082 6.244c1.15 1.15 3.946 .218 6.245 -2.081z", "M7.492 11.818c.362 .362 .768 .676 1.208 .934l6.895 4.047c1.078 .557 2.255 -.075 3.692 -1.512c1.437 -1.437 2.07 -2.614 1.512 -3.692c-.372 -.718 -1.72 -3.017 -4.047 -6.895a6.015 6.015 0 0 0 -.934 -1.208") }
        val Build: ImageVector by lazy { outline("tool", "M7 10h3v-3l-3.5 -3.5a6 6 0 0 1 8 8l6 6a2 2 0 0 1 -3 3l-6 -6a6 6 0 0 1 -8 -8l3.5 3.5") }
        val Cached: ImageVector by lazy { outline("reload", "M19.933 13.041a8 8 0 1 1 -9.925 -8.788c3.899 -1 7.935 1.007 9.425 4.747", "M20 4v5h-5") }
        val Calendar: ImageVector by lazy { outline("calendar", "M4 7a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12z", "M16 3v4", "M8 3v4", "M4 11h16", "M11 15h1", "M12 15v3") }
        val Call: ImageVector by lazy { outline("phone", "M5 4h4l2 5l-2.5 1.5a11 11 0 0 0 5 5l1.5 -2.5l5 2v4a2 2 0 0 1 -2 2a16 16 0 0 1 -15 -15a2 2 0 0 1 2 -2") }
        val CallEnd: ImageVector by lazy { outline("phone-off", "M3 21l18 -18", "M5.831 14.161a15.946 15.946 0 0 1 -2.831 -8.161a2 2 0 0 1 2 -2h4l2 5l-2.5 1.5c.108 .22 .223 .435 .345 .645m1.751 2.277c.843 .84 1.822 1.544 2.904 2.078l1.5 -2.5l5 2v4a2 2 0 0 1 -2 2a15.963 15.963 0 0 1 -10.344 -4.657") }
        val Carpet: ImageVector by lazy { outline("grid-dots", "M5 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M19 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M5 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M19 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M5 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M19 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
        val Chair: ImageVector by lazy { outline("armchair", "M5 11a2 2 0 0 1 2 2v2h10v-2a2 2 0 1 1 4 0v4a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-4a2 2 0 0 1 2 -2z", "M5 11v-5a3 3 0 0 1 3 -3h8a3 3 0 0 1 3 3v5", "M6 19v2", "M18 19v2") }
        val Check: ImageVector by lazy { outline("check", "M5 12l5 5l10 -10") }
        val CheckCircle: ImageVector by lazy { outline("circle-check", "M12 12m-9 0a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", "M9 12l2 2l4 -4") }
        val Checkroom: ImageVector by lazy { outline("hanger", "M14 6a2 2 0 1 0 -4 0c0 1.667 .67 3 2 4h-.008l7.971 4.428a2 2 0 0 1 1.029 1.749v.823a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-.823a2 2 0 0 1 1.029 -1.749l7.971 -4.428") }
        val CleaningServices: ImageVector by lazy { outline("brush", "M3 21v-4a4 4 0 1 1 4 4h-4", "M21 3a16 16 0 0 0 -12.8 10.2", "M21 3a16 16 0 0 1 -10.2 12.8", "M10.6 9a9 9 0 0 1 4.4 4.4") }
        val Close: ImageVector by lazy { outline("x", "M18 6l-12 12", "M6 6l12 12") }
        val Cloud: ImageVector by lazy { outline("cloud", "M6.657 18c-2.572 0 -4.657 -2.007 -4.657 -4.483c0 -2.475 2.085 -4.482 4.657 -4.482c.393 -1.762 1.794 -3.2 3.675 -3.773c1.88 -.572 3.956 -.193 5.444 1c1.488 1.19 2.162 3.007 1.77 4.769h.99c1.913 0 3.464 1.56 3.464 3.486c0 1.927 -1.551 3.487 -3.465 3.487h-11.878") }
        val ContentCopy: ImageVector by lazy { outline("copy", "M7 7m0 2.667a2.667 2.667 0 0 1 2.667 -2.667h8.666a2.667 2.667 0 0 1 2.667 2.667v8.666a2.667 2.667 0 0 1 -2.667 2.667h-8.666a2.667 2.667 0 0 1 -2.667 -2.667z", "M4.012 16.737a2.005 2.005 0 0 1 -1.012 -1.737v-10c0 -1.1 .9 -2 2 -2h10c.75 0 1.158 .385 1.5 1") }
        val CreditCard: ImageVector by lazy { outline("credit-card", "M3 5m0 3a3 3 0 0 1 3 -3h12a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3z", "M3 10l18 0", "M7 15l.01 0", "M11 15l2 0") }
        val Cube: ImageVector by lazy { outline("cube", "M21 16.008v-8.018a1.98 1.98 0 0 0 -1 -1.717l-7 -4.008a2.016 2.016 0 0 0 -2 0l-7 4.008c-.619 .355 -1 1.01 -1 1.718v8.018c0 .709 .381 1.363 1 1.717l7 4.008a2.016 2.016 0 0 0 2 0l7 -4.008c.619 -.355 1 -1.01 1 -1.718z", "M12 22v-10", "M12 12l8.73 -5.04", "M3.27 6.96l8.73 5.04") }
        val Deck: ImageVector by lazy { outline("plant", "M7 15h10v4a2 2 0 0 1 -2 2h-6a2 2 0 0 1 -2 -2v-4z", "M12 9a6 6 0 0 0 -6 -6h-3v2a6 6 0 0 0 6 6h3", "M12 11a6 6 0 0 1 6 -6h3v1a6 6 0 0 1 -6 6h-3", "M12 15l0 -6") }
        val Delete: ImageVector by lazy { outline("trash", "M4 7l16 0", "M10 11l0 6", "M14 11l0 6", "M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2 -2l1 -12", "M9 7v-3a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v3") }
        val Dns: ImageVector by lazy { outline("server", "M3 4m0 3a3 3 0 0 1 3 -3h12a3 3 0 0 1 3 3v2a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3z", "M3 12m0 3a3 3 0 0 1 3 -3h12a3 3 0 0 1 3 3v2a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3z", "M7 8l0 .01", "M7 16l0 .01") }
        val Dock: ImageVector by lazy { outline("square-rounded", "M12 3c7.2 0 9 1.8 9 9s-1.8 9 -9 9s-9 -1.8 -9 -9s1.8 -9 9 -9z") }
        val Download: ImageVector by lazy { outline("download", "M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2 -2v-2", "M7 11l5 5l5 -5", "M12 4l0 12") }
        val Edit: ImageVector by lazy { outline("pencil", "M4 20h4l10.5 -10.5a2.828 2.828 0 1 0 -4 -4l-10.5 10.5v4", "M13.5 6.5l4 4") }
        val Error: ImageVector by lazy { outline("alert-circle", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M12 8v4", "M12 16h.01") }
        val ErrorOutline: ImageVector by lazy { outline("alert-circle", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M12 8v4", "M12 16h.01") }
        val Favorite: ImageVector by lazy { outline("heart", "M19.5 12.572l-7.5 7.428l-7.5 -7.428a5 5 0 1 1 7.5 -6.566a5 5 0 1 1 7.5 6.572") }
        val FilterAlt: ImageVector by lazy { outline("filter", "M4 4h16v2.172a2 2 0 0 1 -.586 1.414l-4.414 4.414v7l-6 2v-8.5l-4.48 -4.928a2 2 0 0 1 -.52 -1.345v-2.227z") }
        val Gamepad: ImageVector by lazy { outline("device-gamepad-2", "M12 5h3.5a5 5 0 0 1 0 10h-5.5l-4.015 4.227a2.3 2.3 0 0 1 -3.923 -2.035l1.634 -8.173a5 5 0 0 1 4.904 -4.019h3.4z", "M14 15l4.07 4.284a2.3 2.3 0 0 0 3.925 -2.023l-1.6 -8.232", "M8 9v2", "M7 10h2", "M14 10h2") }
        val GridView: ImageVector by lazy { outline("layout-grid", "M4 4m0 1a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1z", "M14 4m0 1a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1z", "M4 14m0 1a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1z", "M14 14m0 1a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1z") }
        val History: ImageVector by lazy { outline("history", "M12 8l0 4l2 2", "M3.05 11a9 9 0 1 1 .5 4m-.5 5v-5h5") }
        val Home: ImageVector by lazy { outline("home", "M5 12l-2 0l9 -9l9 9l-2 0", "M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-7", "M9 21v-6a2 2 0 0 1 2 -2h2a2 2 0 0 1 2 2v6") }
        val HorizontalRule: ImageVector by lazy { outline("minus", "M5 12l14 0") }
        val Info: ImageVector by lazy { outline("info-circle", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M12 9h.01", "M11 12h1v4h1") }
        val KeyboardArrowDown: ImageVector by lazy { outline("chevron-down", "M6 9l6 6l6 -6") }
        val KeyboardArrowUp: ImageVector by lazy { outline("chevron-up", "M6 15l6 -6l6 6") }
        val Kitchen: ImageVector by lazy { outline("fridge", "M5 3m0 2a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2z", "M5 10h14", "M9 13v3", "M9 6v1") }
        val Language: ImageVector by lazy { outline("world", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M3.6 9h16.8", "M3.6 15h16.8", "M11.5 3a17 17 0 0 0 0 18", "M12.5 3a17 17 0 0 1 0 18") }
        val Layers: ImageVector by lazy { outline("stack-2", "M12 4l-8 4l8 4l8 -4l-8 -4", "M4 12l8 4l8 -4", "M4 16l8 4l8 -4") }
        val Lightbulb: ImageVector by lazy { outline("bulb", "M3 12h1m8 -9v1m8 8h1m-15.4 -6.4l.7 .7m12.1 -.7l-.7 .7", "M9 16a5 5 0 1 1 6 0a3.5 3.5 0 0 0 -1 3a2 2 0 0 1 -4 0a3.5 3.5 0 0 0 -1 -3", "M9.7 17l4.6 0") }
        val Link: ImageVector by lazy { outline("link", "M9 15l6 -6", "M11 6l.463 -.536a5 5 0 0 1 7.071 7.072l-.534 .464", "M13 18l-.397 .534a5.068 5.068 0 0 1 -7.127 0a4.972 4.972 0 0 1 0 -7.071l.524 -.463") }
        val LocalFlorist: ImageVector by lazy { outline("plant-2", "M2 9a10 10 0 1 0 20 0", "M12 19a10 10 0 0 1 10 -10", "M2 9a10 10 0 0 1 10 10", "M12 4a9.7 9.7 0 0 1 2.99 7.5", "M9.01 11.5a9.7 9.7 0 0 1 2.99 -7.5") }
        val LocationOn: ImageVector by lazy { outline("map-pin", "M9 11a3 3 0 1 0 6 0a3 3 0 0 0 -6 0", "M17.657 16.657l-4.243 4.243a2 2 0 0 1 -2.827 0l-4.244 -4.243a8 8 0 1 1 11.314 0z") }
        val Lock: ImageVector by lazy { outline("lock", "M5 13a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2v6a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-6z", "M11 16a1 1 0 1 0 2 0a1 1 0 0 0 -2 0", "M8 11v-4a4 4 0 1 1 8 0v4") }
        val Map: ImageVector by lazy { outline("map-2", "M12 18.5l-3 -1.5l-6 3v-13l6 -3l6 3l6 -3v7.5", "M9 4v13", "M15 7v5.5", "M21.121 20.121a3 3 0 1 0 -4.242 0c.418 .419 1.125 1.045 2.121 1.879c1.051 -.89 1.759 -1.516 2.121 -1.879z", "M19 18v.01") }
        val MeetingRoom: ImageVector by lazy { outline("door", "M14 12v.01", "M3 21h18", "M6 21v-16a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v16") }
        val Memory: ImageVector by lazy { outline("cpu", "M5 5m0 1a1 1 0 0 1 1 -1h12a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-12a1 1 0 0 1 -1 -1z", "M9 9h6v6h-6z", "M3 10h2", "M3 14h2", "M10 3v2", "M14 3v2", "M21 10h-2", "M21 14h-2", "M14 21v-2", "M10 21v-2") }
        val Mic: ImageVector by lazy { outline("microphone", "M9 2m0 3a3 3 0 0 1 3 -3h0a3 3 0 0 1 3 3v5a3 3 0 0 1 -3 3h0a3 3 0 0 1 -3 -3z", "M5 10a7 7 0 0 0 14 0", "M8 21l8 0", "M12 17l0 4") }
        val MonitorHeart: ImageVector by lazy { outline("activity", "M3 12h4l3 8l4 -16l3 8h4") }
        val MonitorWeight: ImageVector by lazy { outline("scale", "M7 20l10 0", "M6 6l6 -1l6 1", "M12 3l0 17", "M9 12l-3 -6l-3 6a3 3 0 0 0 6 0", "M21 12l-3 -6l-3 6a3 3 0 0 0 6 0") }
        val MoreHoriz: ImageVector by lazy { outline("dots", "M5 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M19 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
        val MoreVert: ImageVector by lazy { outline("dots-vertical", "M12 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M12 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
        val Notifications: ImageVector by lazy { outline("bell", "M10 5a2 2 0 1 1 4 0a7 7 0 0 1 4 6v3a4 4 0 0 0 2 3h-16a4 4 0 0 0 2 -3v-3a7 7 0 0 1 4 -6", "M9 17v1a3 3 0 0 0 6 0v-1") }
        val Pause: ImageVector by lazy { outline("player-pause", "M6 5m0 1a1 1 0 0 1 1 -1h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1z", "M14 5m0 1a1 1 0 0 1 1 -1h2a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-2a1 1 0 0 1 -1 -1z") }
        val Person: ImageVector by lazy { outline("user", "M8 7a4 4 0 1 0 8 0a4 4 0 0 0 -8 0", "M6 21v-2a4 4 0 0 1 4 -4h4a4 4 0 0 1 4 4v2") }
        val Pets: ImageVector by lazy { outline("paw", "M14.7 13.5c-1.1 -2 -1.441 -2.5 -2.7 -2.5c-1.259 0 -1.736 .755 -2.836 2.747c-.942 1.703 -2.846 1.845 -3.321 3.291c-.097 .265 -.145 .677 -.143 .962c0 1.176 .787 2 1.8 2c1.259 0 3 -1 4.5 -1s3.241 1 4.5 1c1.013 0 1.8 -.823 1.8 -2c0 -.285 -.049 -.697 -.146 -.962c-.475 -1.451 -2.512 -1.835 -3.454 -3.538z", "M20.188 8.082a1.039 1.039 0 0 0 -.406 -.082h-.015c-.735 .012 -1.56 .75 -1.993 1.866c-.519 1.335 -.28 2.7 .538 3.052c.129 .055 .267 .082 .406 .082c.739 0 1.575 -.742 2.011 -1.866c.516 -1.335 .273 -2.7 -.54 -3.052z", "M9.474 9c.055 0 .109 0 .163 -.011c.944 -.128 1.533 -1.346 1.32 -2.722c-.203 -1.297 -1.047 -2.267 -1.932 -2.267c-.055 0 -.109 0 -.163 .011c-.944 .128 -1.533 1.346 -1.32 2.722c.204 1.293 1.048 2.267 1.933 2.267z", "M16.456 6.733c.214 -1.376 -.375 -2.594 -1.32 -2.722a1.164 1.164 0 0 0 -.162 -.011c-.885 0 -1.728 .97 -1.93 2.267c-.214 1.376 .375 2.594 1.32 2.722c.054 .007 .108 .011 .162 .011c.885 0 1.73 -.974 1.93 -2.267z", "M5.69 12.918c.816 -.352 1.054 -1.719 .536 -3.052c-.436 -1.124 -1.271 -1.866 -2.009 -1.866c-.14 0 -.277 .027 -.407 .082c-.816 .352 -1.054 1.719 -.536 3.052c.436 1.124 1.271 1.866 2.009 1.866c.14 0 .277 -.027 .407 -.082z") }
        val PinDrop: ImageVector by lazy { outline("map-pin-2", "M12 18.5l-3 -1.5l-6 3v-13l6 -3l6 3l6 -3v7", "M9 4v13", "M15 7v5", "M21.121 20.121a3 3 0 1 0 -4.242 0c.418 .419 1.125 1.045 2.121 1.879c1.051 -.89 1.759 -1.516 2.121 -1.879z", "M19 18v.01") }
        val Place: ImageVector by lazy { outline("map-pin", "M9 11a3 3 0 1 0 6 0a3 3 0 0 0 -6 0", "M17.657 16.657l-4.243 4.243a2 2 0 0 1 -2.827 0l-4.244 -4.243a8 8 0 1 1 11.314 0z") }
        val PlayArrow: ImageVector by lazy { outline("player-play", "M7 4v16l13 -8z") }
        val Power: ImageVector by lazy { outline("plug", "M9.785 6l8.215 8.215l-2.054 2.054a5.81 5.81 0 1 1 -8.215 -8.215l2.054 -2.054z", "M4 20l3.5 -3.5", "M15 4l-3.5 3.5", "M20 9l-3.5 3.5") }
        val RecordVoiceOver: ImageVector by lazy { outline("speakerphone", "M18 8a3 3 0 0 1 0 6", "M10 8v11a1 1 0 0 1 -1 1h-1a1 1 0 0 1 -1 -1v-5", "M12 8h0l4.524 -3.77a.9 .9 0 0 1 1.476 .692v12.156a.9 .9 0 0 1 -1.476 .692l-4.524 -3.77h-8a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h8") }
        val Refresh: ImageVector by lazy { outline("refresh", "M20 11a8.1 8.1 0 0 0 -15.5 -2m-.5 -4v4h4", "M4 13a8.1 8.1 0 0 0 15.5 2m.5 4v-4h-4") }
        val Reorder: ImageVector by lazy { outline("grip-vertical", "M9 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M9 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M9 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M15 5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M15 12m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M15 19m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
        val Repeat: ImageVector by lazy { outline("repeat", "M4 12v-3a3 3 0 0 1 3 -3h13m-3 -3l3 3l-3 3", "M20 12v3a3 3 0 0 1 -3 3h-13m3 3l-3 -3l3 -3") }
        val Restaurant: ImageVector by lazy { outline("tools-kitchen-2", "M19 3v12h-5c-.023 -3.681 .184 -7.406 5 -12zm0 12v6h-1v-3m-10 -14v17m-3 -17v3a3 3 0 1 0 6 0v-3") }
        val RotateRight: ImageVector by lazy { outline("rotate-rectangle", "M10.09 4.01l.496 -.495a2 2 0 0 1 2.828 0l7.071 7.07a2 2 0 0 1 0 2.83l-7.07 7.07a2 2 0 0 1 -2.83 0l-7.07 -7.07a2 2 0 0 1 0 -2.83l3.535 -3.535h-3.988", "M7.05 11.038v-3.988") }
        val Route: ImageVector by lazy { outline("route", "M3 19a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M19 7a2 2 0 1 0 0 -4a2 2 0 0 0 0 4z", "M11 19h5.5a3.5 3.5 0 0 0 0 -7h-8a3.5 3.5 0 0 1 0 -7h4.5") }
        val Router: ImageVector by lazy { outline("router", "M3 13m0 2a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v4a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2z", "M17 17l0 .01", "M13 17l0 .01", "M15 13l0 -2", "M11.75 8.75a4 4 0 0 1 6.5 0", "M8.5 6.5a8 8 0 0 1 13 0") }
        val Schedule: ImageVector by lazy { outline("clock", "M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0", "M12 7v5l3 3") }
        val Science: ImageVector by lazy { outline("flask", "M9 3l6 0", "M10 9l4 0", "M10 3v6l-4 11a.7 .7 0 0 0 .5 1h11a.7 .7 0 0 0 .5 -1l-4 -11v-6") }
        val SelectAll: ImageVector by lazy { outline("select-all", "M8 8m0 1a1 1 0 0 1 1 -1h6a1 1 0 0 1 1 1v6a1 1 0 0 1 -1 1h-6a1 1 0 0 1 -1 -1z", "M12 20v.01", "M16 20v.01", "M8 20v.01", "M4 20v.01", "M4 16v.01", "M4 12v.01", "M4 8v.01", "M4 4v.01", "M8 4v.01", "M12 4v.01", "M16 4v.01", "M20 4v.01", "M20 8v.01", "M20 12v.01", "M20 16v.01", "M20 20v.01") }
        val Sensors: ImageVector by lazy { outline("eye", "M10 12a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M21 12c-2.4 4 -5.4 6 -9 6c-3.6 0 -6.6 -2 -9 -6c2.4 -4 5.4 -6 9 -6c3.6 0 6.6 2 9 6") }
        val Settings: ImageVector by lazy { outline("settings", "M10.325 4.317c.426 -1.756 2.924 -1.756 3.35 0a1.724 1.724 0 0 0 2.573 1.066c1.543 -.94 3.31 .826 2.37 2.37a1.724 1.724 0 0 0 1.065 2.572c1.756 .426 1.756 2.924 0 3.35a1.724 1.724 0 0 0 -1.066 2.573c.94 1.543 -.826 3.31 -2.37 2.37a1.724 1.724 0 0 0 -2.572 1.065c-.426 1.756 -2.924 1.756 -3.35 0a1.724 1.724 0 0 0 -2.573 -1.066c-1.543 .94 -3.31 -.826 -2.37 -2.37a1.724 1.724 0 0 0 -1.065 -2.572c-1.756 -.426 -1.756 -2.924 0 -3.35a1.724 1.724 0 0 0 1.066 -2.573c-.94 -1.543 .826 -3.31 2.37 -2.37c1 .608 2.296 .07 2.572 -1.065z", "M9 12a3 3 0 1 0 6 0a3 3 0 0 0 -6 0") }
        val Share: ImageVector by lazy { outline("share", "M6 12m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M18 6m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M18 18m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M8.7 10.7l6.6 -3.4", "M8.7 13.3l6.6 3.4") }
        val ShoppingBag: ImageVector by lazy { outline("shopping-bag", "M6.331 8h11.339a2 2 0 0 1 1.977 2.304l-1.255 8.152a3 3 0 0 1 -2.966 2.544h-6.852a3 3 0 0 1 -2.965 -2.544l-1.255 -8.152a2 2 0 0 1 1.977 -2.304z", "M9 11v-5a3 3 0 0 1 6 0v5") }
        val SkipNext: ImageVector by lazy { outline("player-skip-forward", "M4 5v14l12 -7z", "M20 5l0 14") }
        val Stop: ImageVector by lazy { outline("player-stop", "M5 5m0 2a2 2 0 0 1 2 -2h10a2 2 0 0 1 2 2v10a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2z") }
        val SystemUpdate: ImageVector by lazy { outline("device-mobile-down", "M12.5 21h-4.5a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v7", "M11 4h2", "M12 17v.01", "M19 16v6", "M22 19l-3 3l-3 -3") }
        val Tag: ImageVector by lazy { outline("tag", "M7.5 7.5m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M3 6v5.172a2 2 0 0 0 .586 1.414l7.71 7.71a2.41 2.41 0 0 0 3.408 0l5.592 -5.592a2.41 2.41 0 0 0 0 -3.408l-7.71 -7.71a2 2 0 0 0 -1.414 -.586h-5.172a3 3 0 0 0 -3 3z") }
        val Terminal: ImageVector by lazy { outline("terminal-2", "M8 9l3 3l-3 3", "M13 15l3 0", "M3 4m0 2a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2z") }
        val Texture: ImageVector by lazy { outline("texture", "M6 3l-3 3", "M21 18l-3 3", "M11 3l-8 8", "M16 3l-13 13", "M21 3l-18 18", "M21 8l-13 13", "M21 13l-8 8") }
        val Thermostat: ImageVector by lazy { outline("temperature", "M10 13.5a4 4 0 1 0 4 0v-8.5a2 2 0 0 0 -4 0v8.5", "M10 9l4 0") }
        val Timeline: ImageVector by lazy { outline("timeline", "M4 16l6 -7l5 5l5 -6", "M15 14m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M10 9m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M4 16m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0", "M20 8m-1 0a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
        val Tune: ImageVector by lazy { outline("adjustments-horizontal", "M14 6m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M4 6l8 0", "M16 6l4 0", "M8 12m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M4 12l2 0", "M10 12l10 0", "M17 18m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0", "M4 18l11 0", "M19 18l1 0") }
        val Videocam: ImageVector by lazy { outline("video", "M15 10l4.553 -2.276a1 1 0 0 1 1.447 .894v6.764a1 1 0 0 1 -1.447 .894l-4.553 -2.276v-4z", "M3 6m0 2a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2z") }
        val VideocamOff: ImageVector by lazy { outline("video-off", "M3 3l18 18", "M15 11v-1l4.553 -2.276a1 1 0 0 1 1.447 .894v6.764a1 1 0 0 1 -.675 .946", "M10 6h3a2 2 0 0 1 2 2v3m0 4v1a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2h1") }
        val Visibility: ImageVector by lazy { outline("eye", "M10 12a2 2 0 1 0 4 0a2 2 0 0 0 -4 0", "M21 12c-2.4 4 -5.4 6 -9 6c-3.6 0 -6.6 -2 -9 -6c2.4 -4 5.4 -6 9 -6c3.6 0 6.6 2 9 6") }
        val VisibilityOff: ImageVector by lazy { outline("eye-off", "M10.585 10.587a2 2 0 0 0 2.829 2.828", "M16.681 16.673a8.717 8.717 0 0 1 -4.681 1.327c-3.6 0 -6.6 -2 -9 -6c1.272 -2.12 2.712 -3.678 4.32 -4.674m2.86 -1.146a9.055 9.055 0 0 1 1.82 -.18c3.6 0 6.6 2 9 6c-.666 1.11 -1.379 2.067 -2.138 2.87", "M3 3l18 18") }
        val VpnKey: ImageVector by lazy { outline("key", "M16.555 3.843l3.602 3.602a2.877 2.877 0 0 1 0 4.069l-2.643 2.643a2.877 2.877 0 0 1 -4.069 0l-.301 -.301l-6.558 6.558a2 2 0 0 1 -1.239 .578l-.175 .008h-1.172a1 1 0 0 1 -.993 -.883l-.007 -.117v-1.172a2 2 0 0 1 .467 -1.284l.119 -.13l.414 -.414h2v-2h2v-2l2.144 -2.144l-.301 -.301a2.877 2.877 0 0 1 0 -4.069l2.643 -2.643a2.877 2.877 0 0 1 4.069 0z", "M15 9h.01") }
        val Warning: ImageVector by lazy { outline("alert-triangle", "M12 9v4", "M10.363 3.591l-8.106 13.534a1.914 1.914 0 0 0 1.636 2.871h16.214a1.914 1.914 0 0 0 1.636 -2.87l-8.106 -13.536a1.914 1.914 0 0 0 -3.274 0z", "M12 16h.01") }
        val WaterDrop: ImageVector by lazy { outline("droplet", "M7.502 19.423c2.602 2.105 6.395 2.105 8.996 0c2.602 -2.105 3.262 -5.708 1.566 -8.546l-4.89 -7.26c-.42 -.625 -1.287 -.803 -1.936 -.397a1.376 1.376 0 0 0 -.41 .397l-4.893 7.26c-1.695 2.838 -1.035 6.441 1.567 8.546z") }
        val Weekend: ImageVector by lazy { outline("sofa", "M4 11a2 2 0 0 1 2 2v1h12v-1a2 2 0 1 1 4 0v5a1 1 0 0 1 -1 1h-18a1 1 0 0 1 -1 -1v-5a2 2 0 0 1 2 -2z", "M4 11v-3a3 3 0 0 1 3 -3h10a3 3 0 0 1 3 3v3", "M12 5v9") }
        val Wifi: ImageVector by lazy { outline("wifi", "M12 18l.01 0", "M9.172 15.172a4 4 0 0 1 5.656 0", "M6.343 12.343a8 8 0 0 1 11.314 0", "M3.515 9.515c4.686 -4.687 12.284 -4.687 17 0") }
    }

    val Default = Filled

    /** Kept apart only because the screens name them so. */
    object AutoMirrored {
        object Filled {
            val ArrowBack: ImageVector by lazy { outline("chevron-left", "M15 6l-6 6l6 6") }
            val Chat: ImageVector by lazy { outline("message", "M8 9h8", "M8 13h6", "M18 4a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3h-5l-5 3v-3h-2a3 3 0 0 1 -3 -3v-8a3 3 0 0 1 3 -3h12z") }
            val KeyboardArrowLeft: ImageVector by lazy { outline("chevron-left", "M15 6l-6 6l6 6") }
            val KeyboardArrowRight: ImageVector by lazy { outline("chevron-right", "M9 6l6 6l-6 6") }
            val Logout: ImageVector by lazy { outline("logout", "M14 8v-2a2 2 0 0 0 -2 -2h-7a2 2 0 0 0 -2 2v12a2 2 0 0 0 2 2h7a2 2 0 0 0 2 -2v-2", "M9 12h12l-3 -3", "M18 15l3 -3") }
            val OpenInNew: ImageVector by lazy { outline("external-link", "M12 6h-6a2 2 0 0 0 -2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-6", "M11 13l9 -9", "M15 4h5v5") }
            val PlaylistPlay: ImageVector by lazy { outline("playlist", "M14 17m-3 0a3 3 0 1 0 6 0a3 3 0 1 0 -6 0", "M17 17v-13h4", "M13 5h-10", "M3 9l10 0", "M9 13h-6") }
            val RotateLeft: ImageVector by lazy { outline("rotate", "M19.95 11a8 8 0 1 0 -.5 4m.5 5v-5h-5") }
            val RotateRight: ImageVector by lazy { outline("rotate-clockwise", "M4.05 11a8 8 0 1 1 .5 4m-.5 5v-5h5") }
            val VolumeUp: ImageVector by lazy { outline("volume", "M15 8a5 5 0 0 1 0 8", "M17.7 5a9 9 0 0 1 0 14", "M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a.8 .8 0 0 1 1.5 .5v14a.8 .8 0 0 1 -1.5 .5l-3.5 -4.5") }
        }
    }
}

/** Drawn at 1.5 on a 24 grid, a little lighter than Tabler's own 2. */
private const val STROKE = 1.5f

private fun outline(name: String, vararg paths: String): ImageVector =
    ImageVector.Builder(name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
        for (d in paths) addPath(
            pathData = addPathNodes(d),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = STROKE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
