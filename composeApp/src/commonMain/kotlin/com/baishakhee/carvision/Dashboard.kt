@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.baishakhee.carvision

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

expect fun Frame.asBitmap(): ImageBitmap

private val Navy = Color(0xFF0B2248)
private val NavyLight = Color(0xFF18355C)
private val Blue = Color(0xFF315BE8)
private val BlueSoft = Color(0xFFEAF0FF)
private val Green = Color(0xFF108744)
private val GreenSoft = Color(0xFFE6F7EC)
private val Amber = Color(0xFFB76B12)
private val AmberSoft = Color(0xFFFFF3DD)
private val Red = Color(0xFFBB2938)
private val RedSoft = Color(0xFFFFEEF0)
private val Purple = Color(0xFF774ACE)
private val PurpleSoft = Color(0xFFF2ECFF)
private val Ink = Color(0xFF16243C)
private val Subtle = Color(0xFF62738C)
private val Border = Color(0xFFE1E7F0)
private val PageBg = Color(0xFFF4F7FB)
private val Slate = Color(0xFF708099)
private val White = Color.White
private val PanelShape = RoundedCornerShape(14.dp)

private enum class Glyph { CAR, HOME, CAMERA, LIST, CLOCK, CHART, SETTINGS, DATABASE, MENU, PLAY, PAUSE, STOP, REFRESH, EXPAND, CLOSE, CHEVRON, DOWN, EXPORT, CHECK, ALERT, SEARCH, TARGET, ROTATE, INFO, LINK }
private enum class Destination(val title: String, val icon: Glyph, val short: String = title) {
    DASHBOARD("Dashboard", Glyph.HOME, "Home"),
    LIVE("Live Monitor", Glyph.CAMERA, "Live"),
    PITSTOPS("Vehicles", Glyph.LIST),
    HISTORY("Dwell History", Glyph.CLOCK, "History"),
    REPORTS("Reports", Glyph.CHART),
    SETTINGS("Settings", Glyph.SETTINGS)
}
private enum class Layout { MOBILE, TABLET, DESKTOP }

/** Vector line icons render at native pixel density without additional dependencies. */
@Composable
private fun AppIcon(glyph: Glyph, tint: Color = Ink, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        scale(this.size.width / 24f, this.size.height / 24f, pivot = Offset.Zero) {
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(tint, Offset(x1,y1),Offset(x2,y2),strokeWidth=1.8f,cap=StrokeCap.Round)
            fun path(vararg points: Float, close: Boolean = false) {
                if (points.size < 4) return
                val p = Path().apply {
                    moveTo(points[0], points[1])
                    for(i in 2 until points.size step 2) lineTo(points[i],points[i+1])
                    if(close) close()
                }
                drawPath(p,tint,style=Stroke(1.8f,cap=StrokeCap.Round))
            }
            fun rect(x:Float,y:Float,w:Float,h:Float,r:Float=2f) =
                drawRoundRect(tint,Offset(x,y),Size(w,h),CornerRadius(r),style=Stroke(1.7f))
            fun circle(x:Float,y:Float,r:Float,filled:Boolean=false) {
                if(filled) drawCircle(tint,r,Offset(x,y)) else drawCircle(tint,r,Offset(x,y),style=Stroke(1.8f))
            }
            when(glyph) {
                Glyph.CAR -> {
                    path(3f,11f,5.5f,5.5f,18.5f,5.5f,21f,11f)
                    rect(2.5f,11f,19f,8f,2f)
                    line(4f,19f,4f,21f);line(20f,19f,20f,21f)
                    line(7f,8f,17f,8f);circle(6.5f,15f,1.2f,true);circle(17.5f,15f,1.2f,true)
                    line(10f,16f,14f,16f)
                }
                Glyph.HOME -> {path(3f,11f,12f,3f,21f,11f);path(5f,10f,5f,21f,10f,21f,10f,15f,14f,15f,14f,21f,19f,21f,19f,10f)}
                Glyph.CAMERA -> {rect(2.5f,6f,13f,12f);path(16f,10f,21f,7f,21f,17f,16f,14f);circle(9f,12f,2f)}
                Glyph.LIST -> {rect(4f,4f,16f,17f);line(8f,2.5f,8f,6.5f);line(16f,2.5f,16f,6.5f);line(4f,9f,20f,9f);line(8f,13f,16f,13f);line(8f,17f,13f,17f)}
                Glyph.CLOCK -> {circle(12f,13f,8f);line(12f,9f,12f,13f);line(12f,13f,15f,15f);line(9f,2f,15f,2f);line(12f,2f,12f,5f)}
                Glyph.CHART -> {line(4f,4f,4f,20f);line(4f,20f,21f,20f);rect(7f,13f,3f,7f,.6f);rect(12f,9f,3f,11f,.6f);rect(17f,5f,3f,15f,.6f)}
                Glyph.SETTINGS -> {
                    path(10f,3f,14f,3f,15f,6f,18.5f,6f,20.5f,9.5f,18.5f,12f,20.5f,14.5f,18.5f,18f,15f,18f,14f,21f,10f,21f,9f,18f,5.5f,18f,3.5f,14.5f,5.5f,12f,3.5f,9.5f,5.5f,6f,9f,6f,close=true)
                    circle(12f,12f,3f)
                }
                Glyph.DATABASE -> {
                    drawOval(tint,Offset(4f,2.5f),Size(16f,6f),style=Stroke(1.7f))
                    line(4f,5.5f,4f,18f);line(20f,5.5f,20f,18f)
                    for(y in listOf(8f,14f,18f)) drawArc(tint,0f,180f,false,Offset(4f,y-3f),Size(16f,6f),style=Stroke(1.7f))
                }
                Glyph.MENU -> {line(4f,6f,20f,6f);line(4f,12f,20f,12f);line(4f,18f,20f,18f)}
                Glyph.PLAY -> {path(8f,4f,20f,12f,8f,20f,close=true)}
                Glyph.PAUSE -> {rect(6f,5f,4f,14f,1f);rect(14f,5f,4f,14f,1f)}
                Glyph.STOP -> drawRoundRect(tint,Offset(6f,6f),Size(12f,12f),CornerRadius(1.5f))
                Glyph.REFRESH -> {drawArc(tint,35f,298f,false,Offset(4f,4f),Size(16f,16f),style=Stroke(1.9f,cap=StrokeCap.Round));path(20f,3f,20f,9f,14f,9f)}
                Glyph.EXPAND -> {path(9f,3.5f,3.5f,3.5f,3.5f,9f);path(15f,3.5f,20.5f,3.5f,20.5f,9f);path(3.5f,15f,3.5f,20.5f,9f,20.5f);path(15f,20.5f,20.5f,20.5f,20.5f,15f)}
                Glyph.CLOSE -> {line(5f,5f,19f,19f);line(19f,5f,5f,19f)}
                Glyph.CHEVRON -> path(9f,5f,16f,12f,9f,19f)
                Glyph.DOWN -> path(6f,9f,12f,15f,18f,9f)
                Glyph.EXPORT -> {line(12f,3f,12f,15f);path(7f,10f,12f,15f,17f,10f);path(4f,16f,4f,21f,20f,21f,20f,16f)}
                Glyph.CHECK -> path(4f,12f,9f,17f,20f,6f)
                Glyph.ALERT -> {path(12f,3f,22f,21f,2f,21f,close=true);line(12f,9f,12f,14f);circle(12f,17.5f,1f,true)}
                Glyph.SEARCH -> {circle(10f,10f,6f);line(15f,15f,21f,21f)}
                Glyph.TARGET -> {circle(12f,12f,8f);circle(12f,12f,3f);line(12f,1f,12f,5f);line(12f,19f,12f,23f);line(1f,12f,5f,12f);line(19f,12f,23f,12f)}
                Glyph.ROTATE -> {drawArc(tint,35f,280f,false,Offset(4f,4f),Size(16f,16f),style=Stroke(1.8f));path(20f,3f,20f,9f,14f,9f)}
                Glyph.INFO -> {circle(12f,12f,9f);line(12f,11f,12f,17f);circle(12f,7f,1f,true)}
                Glyph.LINK -> {circle(7f,12f,4f);circle(17f,12f,4f);line(8f,12f,16f,12f)}
            }
        }
    }
}

private fun elapsed(ms: Long?): String {
    val total = ((ms ?: 0L) / 1000L).coerceAtLeast(0)
    fun pad(n:Long)=n.toString().padStart(2,'0')
    return "${pad(total/3600)}:${pad(total/60%60)}:${pad(total%60)}"
}
private fun shortDuration(ms:Long?):String {
    val s=ms?.div(1000)?.coerceAtLeast(0)?:return "—"
    return if(s>=3600) elapsed(ms) else if(s>=60) "${s/60}m ${s%60}s" else "${s}s"
}
private fun localDate(ms:Long?):String = ms?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.currentSystemDefault()).date.toString() } ?: "—"
private fun localTime(ms:Long?):String = ms?.let {
    val d=Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.currentSystemDefault())
    "${d.hour.toString().padStart(2,'0')}:${d.minute.toString().padStart(2,'0')}:${d.second.toString().padStart(2,'0')}"
} ?: "—"
private fun UiState.completed() = history.filter { it.status == VisitStatus.COMPLETED }
private fun UiState.statusFor(index:Int): Presence? =
    if(index==settings.pitstop && running) presence else null
private fun statusText(presence:Presence?):String = when(presence) {
    Presence.ACTIVE -> "Active"; Presence.IDLE -> "Idle"; Presence.UNKNOWN -> "Checking"; null -> "Not monitored"
}
private fun statusColor(presence:Presence?):Color = when(presence) {
    Presence.ACTIVE -> Green; Presence.UNKNOWN -> Amber; else -> Slate
}
private fun statusBackground(presence:Presence?):Color = when(presence) {
    Presence.ACTIVE -> GreenSoft; Presence.UNKNOWN -> AmberSoft; else -> PageBg
}

internal data class DashboardActions(
    val refresh: () -> Unit = {},
    val camera: (String) -> Unit = {},
    val pitstop: (Int) -> Unit = {},
    val start: () -> Unit = {},
    val stop: () -> Unit = {},
    val export: () -> Unit = {},
    val settings: (MonitorSettings) -> Unit = {}
)

@Composable
fun Dashboard(vm: PitstopViewModel) {
    val s by vm.state.collectAsState()
    val actions = remember(vm) { DashboardActions(vm::refresh,vm::selectCamera,vm::selectPitstop,vm::start,vm::stop,vm::exportHistory,vm::saveSettings) }
    DashboardContent(s,actions)
}

/** A pure presentation entry point, also used by the desktop UI preview. */
@Composable
internal fun DashboardContent(s: UiState, a: DashboardActions) {
    var destination by remember { mutableStateOf(Destination.DASHBOARD) }
    var mobilePitstops by remember { mutableStateOf(false) }
    var expandedCamera by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    fun navigate(to:Destination) { destination=to;expandedCamera=false;mobilePitstops=false;menuOpen=false }
    MaterialTheme(
        colorScheme = lightColorScheme(primary=Blue,secondary=Purple,background=PageBg,surface=White,onSurface=Ink,onBackground=Ink,error=Red,outline=Border),
        typography = Typography()
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(PageBg)) {
            val layout=when { maxWidth>=1100.dp->Layout.DESKTOP;maxWidth>=660.dp->Layout.TABLET;else->Layout.MOBILE }
            val desktop=layout==Layout.DESKTOP
            val mobile=layout==Layout.MOBILE
            Row(Modifier.fillMaxSize()) {
                if(desktop) Sidebar(destination, s.initialized, ::navigate)
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    TopBar(layout, destination, s, menuOpen, {menuOpen=it}, ::navigate)
                    key(destination, expandedCamera, mobilePitstops) {
                        Column(
                            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal=if(mobile)12.dp else 20.dp,vertical=if(mobile)12.dp else 18.dp),
                            verticalArrangement=Arrangement.spacedBy(if(mobile)12.dp else 16.dp)
                        ) {
                            s.error?.let { ErrorPanel(it,s.running,a.refresh) }
                            if(expandedCamera) {
                                LivePanel(s,a,expanded=true,onExpand={expandedCamera=false})
                                if(!mobile) StatusPanel(s,a)
                            } else when(destination) {
                                Destination.DASHBOARD -> {
                                    if(!mobile) {
                                        if(!desktop) PageHeading("Dashboard", "Monitor vehicle presence and dwell times in real time")
                                        Metrics(s,layout)
                                    }
                                    if(mobile) MobileSwitcher(mobilePitstops,{mobilePitstops=it})
                                    if(!mobilePitstops || !mobile) {
                                        if(desktop) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.Top) {
                                            Column(Modifier.weight(2.2f)){LivePanel(s,a,onExpand={expandedCamera=true},compactPreview=true)}
                                            Column(Modifier.weight(1f)){StatusPanel(s,a)}
                                        } else {
                                            LivePanel(s,a,onExpand={expandedCamera=true},compactPreview=true)
                                            StatusPanel(s,a,compact=true)
                                        }
                                    }
                                    if(desktop) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.Top) {
                                        Column(Modifier.weight(1.04f)){Pitstops(s,a,layout,compact=true)}
                                        Column(Modifier.weight(1.2f)){HistoryPanel(s,a,compact=true,onAll={navigate(Destination.HISTORY)})}
                                    } else {
                                        Pitstops(s,a,layout,compact=true,hideSelected=mobile&&!mobilePitstops)
                                        if(mobile) Metrics(s,layout)
                                        HistoryPanel(s,a,compact=true,onAll={navigate(Destination.HISTORY)})
                                    }
                                }
                                Destination.LIVE -> {
                                    PageHeading("Live Monitor","Select a camera, choose a vehicle and start monitoring.")
                                    if(desktop)Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.Top){
                                        Column(Modifier.weight(2.2f)){LivePanel(s,a,onExpand={expandedCamera=true})}
                                        Column(Modifier.weight(1f)){StatusPanel(s,a)}
                                    }else{LivePanel(s,a,onExpand={expandedCamera=true});StatusPanel(s,a,compact=layout!=Layout.DESKTOP)}
                                    Pitstops(s,a,layout,compact=true)
                                }
                                Destination.PITSTOPS -> {
                                    PageHeading("Vehicles","Select the vehicle slot that receives new detections and dwell records.")
                                    Pitstops(s,a,layout,compact=false)
                                    StatusPanel(s,a,compact=layout!=Layout.DESKTOP)
                                }
                                Destination.HISTORY -> {
                                    PageHeading("Dwell History","Review completed and interrupted sessions stored on this device.")
                                    HistoryPanel(s,a,compact=false,onAll={})
                                }
                                Destination.REPORTS -> {
                                    PageHeading("Reports","Summary of locally recorded vehicle sessions.")
                                    Metrics(s,layout)
                                    ReportPanel(s)
                                    HistoryPanel(s,a,compact=true,onAll={navigate(Destination.HISTORY)})
                                }
                                Destination.SETTINGS -> {
                                    PageHeading("Settings","Configure camera orientation, detection sensitivity and vehicle zones.")
                                    SettingsPanel(s,a,layout)
                                }
                            }
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){
                                AppIcon(Glyph.INFO,Subtle,14.dp)
                                Text(s.detail,color=Subtle,fontSize=11.sp,modifier=Modifier.weight(1f))
                            }
                        }
                    }
                    if(!desktop) BottomNavigation(destination,::navigate)
                }
            }
        }
    }
}

@Composable private fun Sidebar(current:Destination,ready:Boolean,navigate:(Destination)->Unit) {
    Column(Modifier.width(224.dp).fillMaxHeight().background(Navy).padding(horizontal=14.dp,vertical=20.dp)) {
        Brand(White)
        Spacer(Modifier.height(34.dp))
        Destination.entries.forEach { d ->
            val selected = d==current
            Row(
                Modifier.fillMaxWidth().padding(vertical=3.dp).clip(RoundedCornerShape(9.dp)).background(if(selected) Blue else Color.Transparent)
                    .clickable{navigate(d)}.padding(horizontal=13.dp,vertical=13.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)
            ) {
                AppIcon(d.icon,if(selected)White else Color(0xFFD4DFF3),21.dp)
                Text(d.title,color=if(selected)White else Color(0xFFD4DFF3),fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Medium,fontSize=14.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Surface(color=NavyLight,shape=RoundedCornerShape(11.dp),border=BorderStroke(1.dp,Color(0xFF405B82))) {
            Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
                AppIcon(Glyph.DATABASE,Color(0xFF76E4A4),24.dp)
                Column(Modifier.weight(1f)){Text("Local database",color=White,fontWeight=FontWeight.SemiBold,fontSize=13.sp);Text(if(ready)"SQLite · On device" else "Opening SQLite…",color=Color(0xFFB6C6E0),fontSize=11.sp)}
            }
        }
        Text("Car Presence · v1.0",color=Color(0xFF96ABC9),fontSize=11.sp,modifier=Modifier.padding(top=13.dp,start=5.dp))
    }
}

@Composable private fun Brand(tint:Color,compact:Boolean=false) {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
        Box(Modifier.size(if(compact)34.dp else 42.dp).clip(RoundedCornerShape(10.dp)).background(if(tint==White)Color(0xFF224173)else BlueSoft),contentAlignment=Alignment.Center){AppIcon(Glyph.CAR,if(tint==White)White else Blue,if(compact)23.dp else 27.dp)}
        Column {
            Text("Car Presence",color=tint,fontSize=if(compact)15.sp else 17.sp,fontWeight=FontWeight.Bold,lineHeight=19.sp)
            Text("Detection",color=if(tint==White)Color(0xFFD4DFF3) else Subtle,fontSize=if(compact)12.sp else 14.sp,fontWeight=FontWeight.Medium)
        }
    }
}

@Composable private fun TopBar(layout:Layout, current:Destination, s:UiState, menu:Boolean,onMenu:(Boolean)->Unit,navigate:(Destination)->Unit) {
    val desktop=layout==Layout.DESKTOP
    Surface(color=if(desktop)White else Navy,shadowElevation=if(desktop)1.dp else 0.dp) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().heightIn(min=62.dp).padding(horizontal=if(desktop)22.dp else 12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            if(desktop){
                Column(Modifier.weight(1f)){
                    Text("Drive-Thru Monitoring",fontSize=21.sp,fontWeight=FontWeight.Bold,color=Ink)
                    Text("Local vehicle detection",fontSize=11.sp,color=Subtle)
                }
            } else {
                Box {
                    IconControl(Glyph.MENU,"Open navigation",onClick={onMenu(true)},color=White,background=NavyLight,border=Color.Transparent)
                    DropdownMenu(expanded=menu,onDismissRequest={onMenu(false)}){
                        Destination.entries.forEach{d->DropdownMenuItem(text={Text(d.title,color=if(current==d)Blue else Ink)},leadingIcon={AppIcon(d.icon,if(current==d)Blue else Subtle)},onClick={navigate(d)})}
                    }
                }
                Box(Modifier.weight(1f)){Brand(White,true)}
            }
            if(desktop||layout==Layout.TABLET) StatusPill(if(s.initialized)"Local mode · SQLite" else "Opening database",if(s.initialized)Green else Amber,if(s.initialized)GreenSoft else AmberSoft,Glyph.DATABASE)
            else Box(Modifier.size(35.dp).clip(CircleShape).background(NavyLight),contentAlignment=Alignment.Center){AppIcon(Glyph.DATABASE,if(s.initialized)Color(0xFF86EFAC)else White,19.dp)}
        }
    }
}
@Composable private fun BottomNavigation(current:Destination,navigate:(Destination)->Unit) {
    val destinations=listOf(Destination.DASHBOARD,Destination.LIVE,Destination.PITSTOPS,Destination.HISTORY,Destination.SETTINGS)
    Surface(color=White,shadowElevation=6.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal=3.dp,vertical=6.dp),horizontalArrangement=Arrangement.SpaceEvenly){
            destinations.forEach{d->
                val selected=current==d
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable{navigate(d)}.padding(vertical=5.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
                    Box(Modifier.width(43.dp).height(30.dp).clip(RoundedCornerShape(12.dp)).background(if(selected)BlueSoft else Color.Transparent),contentAlignment=Alignment.Center){AppIcon(d.icon,if(selected)Blue else Subtle,21.dp)}
                    Text(d.short,color=if(selected)Blue else Subtle,fontSize=10.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                }
            }
        }
    }
}
@Composable private fun PageHeading(title:String,description:String) {
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)){Text(title,fontSize=23.sp,fontWeight=FontWeight.Bold,color=Ink);Text(description,fontSize=13.sp,color=Subtle)}
}
@Composable private fun Panel(content:@Composable ColumnScope.()->Unit) {
    Surface(Modifier.fillMaxWidth(),shape=PanelShape,color=White,border=BorderStroke(1.dp,Border),shadowElevation=1.dp) {
        Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
    }
}
@Composable private fun SectionTitle(title:String,icon:Glyph?=null,modifier:Modifier=Modifier) {
    Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        icon?.let{AppIcon(it,Blue,20.dp)}
        Text(title,color=Ink,fontSize=16.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun IconControl(glyph:Glyph,label:String,onClick:()->Unit, color:Color=Blue,background:Color=White,border:Color=Border,enabled:Boolean=true) {
    Surface(Modifier.size(40.dp).semantics{contentDescription=label}.clip(RoundedCornerShape(9.dp)).clickable(enabled=enabled,onClick=onClick),
        shape=RoundedCornerShape(9.dp),color=background,border=BorderStroke(1.dp,border)){
        Box(contentAlignment=Alignment.Center){AppIcon(glyph,if(enabled)color else Slate,19.dp)}
    }
}
@Composable private fun StatusPill(text:String,color:Color,background:Color,icon:Glyph?=null) {
    Row(Modifier.clip(RoundedCornerShape(8.dp)).background(background).padding(horizontal=9.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        if(icon!=null)AppIcon(icon,color,14.dp)else Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text,color=color,fontSize=11.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}
@Composable private fun ErrorPanel(error:String,running:Boolean,refresh:()->Unit){
    Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(11.dp),color=RedSoft,border=BorderStroke(1.dp,Color(0xFFF5C5CB))){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            AppIcon(Glyph.ALERT,Red,21.dp)
            Column(Modifier.weight(1f)){Text(if(running)"Camera connection interrupted" else "Action required",color=Red,fontSize=13.sp,fontWeight=FontWeight.Bold);Text(error,color=Ink,fontSize=12.sp)}
            if(!running)TextButton(onClick=refresh){Text("Refresh",color=Red)}
        }
    }
}
@Composable private fun MobileSwitcher(pitstops:Boolean,select:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(White).border(1.dp,Border,RoundedCornerShape(11.dp)).padding(4.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
        listOf(false,true).forEach{p->
            Box(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(if(p==pitstops)Blue else White).clickable{select(p)}.padding(10.dp),contentAlignment=Alignment.Center){
                Text(if(p)"Vehicles" else "Live",color=if(p==pitstops)White else Subtle,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
            }
        }
    }
}

private data class Metric(val label:String,val value:String,val foot:String,val icon:Glyph,val color:Color,val soft:Color)
@Composable private fun Metrics(s:UiState,layout:Layout) {
    val completed=s.completed()
    val active=if(s.running&&s.presence==Presence.ACTIVE)1 else 0
    val idle=if(s.running&&s.presence==Presence.IDLE)1 else 0
    val avg=completed.mapNotNull{it.dwellMs}.let{if(it.isEmpty())"—" else shortDuration(it.average().toLong())}
    val items=listOf(
        Metric("Total sessions",completed.size.toString(),"Completed",Glyph.CAR,Blue,BlueSoft),
        Metric("Active vehicles",active.toString(),"Vehicle present",Glyph.PLAY,Green,GreenSoft),
        Metric("Idle vehicles",idle.toString(),"Monitored & clear",Glyph.PAUSE,Slate,PageBg),
        Metric("Average dwell",avg,"Completed visits",Glyph.CLOCK,Purple,PurpleSoft)
    )
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        items.chunked(if(layout==Layout.MOBILE)2 else 4).forEach{group->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                group.forEach { item ->
                    Surface(Modifier.weight(1f),shape=PanelShape,border=BorderStroke(1.dp,Border),color=White,shadowElevation=1.dp){
                        if(layout!=Layout.MOBILE) Row(Modifier.heightIn(min=86.dp).padding(if(layout==Layout.DESKTOP)12.dp else 8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                            IconTile(item.icon,item.color,item.soft,if(layout==Layout.DESKTOP)40.dp else 30.dp)
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){MetricText(item,showFoot=layout==Layout.DESKTOP)}
                        } else Column(Modifier.heightIn(min=110.dp).padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
                            IconTile(item.icon,item.color,item.soft,32.dp);MetricText(item)
                        }
                    }
                }
            }
        }
    }
}
@Composable private fun MetricText(m:Metric,showFoot:Boolean=true){
    Text(m.label,fontSize=11.sp,fontWeight=FontWeight.Medium,color=Subtle,maxLines=2)
    Text(m.value,fontSize=24.sp,lineHeight=26.sp,color=Ink,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
    if(showFoot)Text(m.foot,fontSize=10.sp,color=Subtle,maxLines=1,overflow=TextOverflow.Ellipsis)
}
@Composable private fun IconTile(glyph:Glyph,tint:Color,bg:Color,size:Dp=40.dp){
    Box(Modifier.size(size).clip(RoundedCornerShape(10.dp)).background(bg),contentAlignment=Alignment.Center){AppIcon(glyph,tint,if(size<=34.dp)20.dp else 24.dp)}
}

@Composable private fun CameraSelector(s:UiState,a:DashboardActions,modifier:Modifier=Modifier) {
    var menu by remember{mutableStateOf(false)}
    Box(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min=40.dp).clip(RoundedCornerShape(9.dp)).border(1.dp,Border,RoundedCornerShape(9.dp))
            .clickable(enabled=s.initialized&&!s.busy){menu=true}.padding(horizontal=10.dp,vertical=8.dp),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            AppIcon(Glyph.CAMERA,Blue,18.dp)
            Text(s.camera?.name ?: "Select camera",modifier=Modifier.weight(1f),fontSize=12.sp,fontWeight=FontWeight.Medium,color=Ink,maxLines=1,overflow=TextOverflow.Ellipsis)
            AppIcon(Glyph.DOWN,Subtle,16.dp)
        }
        DropdownMenu(expanded=menu,onDismissRequest={menu=false}){
            if(s.cameras.isEmpty()) DropdownMenuItem(text={Text("No cameras found")},onClick={menu=false;a.refresh()})
            s.cameras.forEach { cam ->
                DropdownMenuItem(text={Column{Text(cam.name,fontWeight=if(cam.id==s.settings.cameraId)FontWeight.Bold else FontWeight.Normal);Text(cam.transport,color=Subtle,fontSize=11.sp)}},
                    leadingIcon={AppIcon(Glyph.CAMERA,Blue)},trailingIcon={if(cam.id==s.settings.cameraId)AppIcon(Glyph.CHECK,Green)},
                    onClick={menu=false;a.camera(cam.id)})
            }
        }
    }
}
@Composable private fun LivePanel(s:UiState,a:DashboardActions,expanded:Boolean=false,onExpand:()->Unit,compactPreview:Boolean=false){
    Panel {
        BoxWithConstraints(Modifier.fillMaxWidth()){
            if(maxWidth>=580.dp) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                SectionTitle("${vehicleLabel(s.settings.pitstop)} – Live Monitor",modifier=Modifier.weight(1f))
                CameraSelector(s,a,Modifier.widthIn(max=240.dp).weight(.95f))
                IconControl(Glyph.REFRESH,"Refresh cameras",a.refresh,enabled=!s.busy)
                IconControl(if(expanded)Glyph.CLOSE else Glyph.EXPAND,if(expanded)"Close expanded preview" else "Expand preview",onExpand)
            } else Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                SectionTitle("${vehicleLabel(s.settings.pitstop)} – Live Monitor")
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
                    CameraSelector(s,a,Modifier.weight(1f))
                    IconControl(Glyph.REFRESH,"Refresh cameras",a.refresh,enabled=!s.busy)
                    IconControl(if(expanded)Glyph.CLOSE else Glyph.EXPAND,if(expanded)"Close expanded preview" else "Expand preview",onExpand)
                }
            }
        }
        CameraPreview(s,expanded,compactPreview)
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            AppIcon(Glyph.TARGET,Subtle,14.dp)
            Text("Detection zone",fontSize=11.sp,color=Subtle,modifier=Modifier.weight(1f))
            Text(if(s.running && s.frame!=null)"${s.inferenceMs} ms · ${s.frames} frames" else s.camera?.transport ?: "Camera offline",fontSize=11.sp,color=Subtle,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}
@Composable private fun CameraPreview(s:UiState,expanded:Boolean,compactPreview:Boolean){
    val frame=s.frame
    val bitmap=remember(frame){frame?.asBitmap()}
    val ratio=frame?.let{it.width.toFloat()/it.height.toFloat()}?:16f/9f
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val maxPreviewHeight=if(expanded)900.dp else if(compactPreview)340.dp else 480.dp
        val previewHeight=minOf(maxWidth/ratio.coerceIn(.75f,2.35f),maxPreviewHeight)
        BoxWithConstraints(Modifier.fillMaxWidth().height(previewHeight).clip(RoundedCornerShape(10.dp)).background(Color(0xFF101E34)),contentAlignment=Alignment.Center){
        if(bitmap!=null&&frame!=null) {
            val w=minOf(maxWidth,maxHeight*ratio)
            val h=w/ratio
            Box(Modifier.size(w,h),contentAlignment=Alignment.Center) {
                Image(bitmap,contentDescription="Live vehicle camera",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
                Canvas(Modifier.matchParentSize()){
                    val roi=s.settings.regions[s.settings.pitstop-1]
                    drawRect(Color(0xFFFFD166),Offset(roi.left*size.width,roi.top*size.height),Size((roi.right-roi.left)*size.width,(roi.bottom-roi.top)*size.height),style=Stroke(2.dp.toPx()))
                    s.boxes.forEach{box->
                        drawRect(if(roi.contains(box))Color(0xFF22E36D)else Color(0xFFFFD166),Offset(box.left*size.width,box.top*size.height),Size((box.right-box.left)*size.width,(box.bottom-box.top)*size.height),style=Stroke(2.5.dp.toPx()))
                    }
                }
            }
            Box(Modifier.align(Alignment.TopStart).padding(10.dp)){
                val active=s.presence==Presence.ACTIVE
                StatusPill(if(active)"Car detected" else if(s.presence==Presence.IDLE)"Zone clear" else "Checking zone",White,if(active)Green else Color(0xE6304057),if(active)Glyph.CAR else Glyph.TARGET)
            }
            Box(Modifier.align(Alignment.BottomStart).padding(9.dp)){
                StatusPill("${vehicleLabel(s.settings.pitstop)}",White,Color(0xE6222D3F))
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(9.dp)){
                StatusPill("Live",Color(0xFF8AF1A9),Color(0xE6222D3F))
            }
        }else{
            Canvas(Modifier.matchParentSize()){
                val grid=Color(0xFF25364D)
                val step=28.dp.toPx()
                var x=0f
                while(x<size.width){drawLine(grid,Offset(x,0f),Offset(x,size.height),strokeWidth=.6f);x+=step}
                var y=0f
                while(y<size.height){drawLine(grid,Offset(0f,y),Offset(size.width,y),strokeWidth=.6f);y+=step}
            }
            Column(Modifier.padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                if(s.busy)CircularProgressIndicator(color=Color(0xFFABC0FF),strokeWidth=3.dp,modifier=Modifier.size(39.dp))
                else Box(Modifier.size(56.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFF243956)),contentAlignment=Alignment.Center){AppIcon(Glyph.CAMERA,Color(0xFFB6CAEA),32.dp)}
                Text(if(s.busy)"Opening camera…" else if(s.running)"Waiting for frames…" else "Camera preview",fontWeight=FontWeight.Bold,color=White,fontSize=17.sp)
                Text(if(s.busy)"Preparing the selected camera and AI model" else if(s.running)"The next valid frame will appear here" else "Select a camera and start monitoring",color=Color(0xFFAEBED6),fontSize=11.sp)
            }
            Box(Modifier.align(Alignment.TopStart).padding(9.dp)){StatusPill(if(s.running)"Connecting"else "Standby",Color(0xFFCBD5E1),Color(0xDD273950))}
        }
        }
    }
}

@Composable private fun StatusPanel(s:UiState,a:DashboardActions,compact:Boolean=false){
    val p=s.statusFor(s.settings.pitstop)
    val tone=statusColor(p)
    val summary:@Composable ()->Unit = {
        Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(12.dp),color=statusBackground(p),border=BorderStroke(1.dp,if(p==Presence.ACTIVE)Color(0xFFBEE7CC)else Color.Transparent)){
            Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                AppIcon(Glyph.CAR,tone,29.dp)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
                    if(compact)Text("${vehicleLabel(s.settings.pitstop)}",color=Subtle,fontSize=11.sp,fontWeight=FontWeight.SemiBold)
                    Text(statusText(p),color=tone,fontSize=if(compact)16.sp else 18.sp,fontWeight=FontWeight.Bold)
                    if(!compact)Text(if(p==Presence.ACTIVE)"Vehicle present"else if(p==Presence.IDLE)"No vehicle"else if(p==Presence.UNKNOWN)"Confirming presence"else "Monitoring stopped",fontSize=11.sp,color=Subtle)
                }
                if(compact)TimerText(s.dwell,tone,16)
            }
        }
    }
    Panel {
        if(compact){
            BoxWithConstraints(Modifier.fillMaxWidth()){
                if(maxWidth>=520.dp) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    Box(Modifier.weight(1f)){summary()}
                    Box(Modifier.width(200.dp)){MonitoringButton(s,a)}
                }else Column(verticalArrangement=Arrangement.spacedBy(9.dp)){summary();MonitoringButton(s,a)}
            }
        }else{
            SectionTitle("${vehicleLabel(s.settings.pitstop)} status")
            summary()
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(PageBg).padding(horizontal=12.dp,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
                Text("Current session",fontSize=11.sp,color=Subtle)
                TimerText(s.dwell,Ink,25)
            }
            StatusLine("Entry confirmation","${s.settings.entrySeconds} s")
            HorizontalDivider(color=Border)
            StatusLine("Clear confirmation","${s.settings.exitSeconds} s")
            HorizontalDivider(color=Border)
            StatusLine("Confidence threshold","${(s.settings.confidence*100).toInt()}%")
            MonitoringButton(s,a)
        }
    }
}
@Composable private fun MonitoringButton(s:UiState,a:DashboardActions){
    if(s.running)OutlinedButton(onClick=a.stop,modifier=Modifier.fillMaxWidth().heightIn(min=42.dp),shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,Red),colors=ButtonDefaults.outlinedButtonColors(contentColor=Red)){
        AppIcon(Glyph.STOP,Red,16.dp);Spacer(Modifier.width(7.dp));Text(if(s.busy)"Cancel monitoring"else "Stop monitoring",fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    } else Button(onClick=a.start,enabled=s.initialized&&s.camera!=null&&!s.busy,modifier=Modifier.fillMaxWidth().heightIn(min=42.dp),shape=RoundedCornerShape(10.dp)){
        AppIcon(Glyph.PLAY,if(s.initialized&&s.camera!=null&&!s.busy)White else Slate,17.dp);Spacer(Modifier.width(7.dp));Text("Start monitoring",fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    }
}
@Composable private fun TimerText(value:Long?,tone:Color,size:Int=18) {
    Text(elapsed(value),fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold,fontSize=size.sp,color=tone,maxLines=1)
}
@Composable private fun StatusLine(label:String,value:String){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Text(label,modifier=Modifier.weight(1f),color=Subtle,fontSize=11.sp);Text(value,fontWeight=FontWeight.SemiBold,color=Ink,fontSize=12.sp)
    }
}
@Composable private fun Pitstops(s:UiState,a:DashboardActions,layout:Layout,compact:Boolean,hideSelected:Boolean=false){
    Panel {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            SectionTitle(if(hideSelected)"Other Vehicles"else "All Vehicles",modifier=Modifier.weight(1f))
            if(!hideSelected)StatusPill("${vehicleLabel(s.settings.pitstop)} selected",Blue,BlueSoft)
        }
        if(layout==Layout.MOBILE){
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
                (1..4).filter{!hideSelected||it!=s.settings.pitstop}.forEach{index->PitstopTile(s,index,a,true)}
            }
        }else{
            val cols=if(layout==Layout.DESKTOP&&!compact)4 else 2
            (1..4).toList().chunked(cols).forEach{items->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
                    items.forEach{index->Box(Modifier.weight(1f)){PitstopTile(s,index,a,compact)}}
                }
            }
        }
        if(!compact)Text("Only the selected vehicle slot receives live detections. Other zones are not monitored.",color=Subtle,fontSize=12.sp)
    }
}
@Composable private fun PitstopTile(s:UiState,index:Int,a:DashboardActions,row:Boolean) {
    val selected=index==s.settings.pitstop
    val p=s.statusFor(index)
    val tone=statusColor(p)
    val bgcolor=if(p==Presence.ACTIVE)GreenSoft else if(selected)BlueSoft else White
    val last=s.history.firstOrNull{it.pitstop==index&&it.status==VisitStatus.COMPLETED}
    Surface(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable(enabled=s.initialized){a.pitstop(index)},shape=RoundedCornerShape(10.dp),color=bgcolor,border=BorderStroke(1.dp,if(selected)if(p==Presence.ACTIVE)Color(0xFF8DD3A8)else Color(0xFF9CB2F8)else Border)){
        if(row) Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
            AppIcon(Glyph.CAR,if(selected&&p!=Presence.ACTIVE)Blue else tone,22.dp)
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Text("${vehicleLabel(index)}",fontSize=13.sp,fontWeight=FontWeight.Bold,color=Ink)
                Text(statusText(p),fontSize=11.sp,color=tone)
            }
            Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(3.dp)){
                if(p==Presence.ACTIVE)TimerText(s.dwell,Green,14)else Text("Last: "+shortDuration(last?.dwellMs),fontSize=11.sp,color=Subtle)
                if(selected)Text("Selected",fontSize=10.sp,fontWeight=FontWeight.Medium,color=if(p==Presence.ACTIVE)Green else Blue)
            }
            AppIcon(if(selected)Glyph.CHECK else Glyph.CHEVRON,if(selected)Blue else Slate,15.dp)
        } else Column(Modifier.padding(11.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                AppIcon(Glyph.CAR,if(selected&&p!=Presence.ACTIVE)Blue else tone,24.dp)
                Spacer(Modifier.weight(1f));if(selected)AppIcon(Glyph.CHECK,Blue,16.dp)
            }
            Text("${vehicleLabel(index)}",fontSize=14.sp,fontWeight=FontWeight.Bold)
            Text(statusText(p),fontSize=12.sp,color=tone,fontWeight=FontWeight.SemiBold)
            if(p==Presence.ACTIVE)TimerText(s.dwell,Green,15)else Text("Last dwell: "+shortDuration(last?.dwellMs),fontSize=11.sp,color=Subtle)
        }
    }
}

@Composable private fun HistoryPanel(s:UiState,a:DashboardActions,compact:Boolean,onAll:()->Unit) {
    var filter by remember{mutableStateOf(0)}
    var statusFilter by remember{mutableStateOf<VisitStatus?>(null)}
    var query by remember{mutableStateOf("")}
    var page by remember{mutableStateOf(0)}
    val filtered=remember(s.history,filter,statusFilter,query){s.history.filter{v->
        (filter==0||v.pitstop==filter)&&(statusFilter==null||v.status==statusFilter)&&
            (query.isBlank()||"${vehicleLabel(v.pitstop)} ${localDate(v.start)} ${localTime(v.start)} ${v.status.name}".contains(query.trim().replace(Regex("(?i)pitstop\\s*"),"Vehicle ").replace(Regex("(?i)vehicle(?=\\d)"),"Vehicle "),ignoreCase=true))
    }}
    val pageSize=15
    val lastPage=(filtered.size-1).coerceAtLeast(0)/pageSize
    val current=page.coerceIn(0,lastPage)
    val records=if(compact)filtered.take(5) else filtered.drop(current*pageSize).take(pageSize)
    Panel {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){
            SectionTitle("Dwell history",Glyph.DATABASE,Modifier.weight(1f))
            IconControl(Glyph.EXPORT,"Export all completed sessions to CSV",a.export,color=Purple,background=PurpleSoft,border=PurpleSoft,enabled=s.initialized&&s.history.any{it.status==VisitStatus.COMPLETED})
            if(compact)TextButton(onClick=onAll,contentPadding=PaddingValues(horizontal=5.dp,vertical=0.dp)){Text("View all",fontSize=12.sp,fontWeight=FontWeight.SemiBold);AppIcon(Glyph.CHEVRON,Blue,14.dp)}
        }
        if(!compact){
            OutlinedTextField(value=query,onValueChange={query=it;page=0},modifier=Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search vehicle, date or status",fontSize=13.sp)},leadingIcon={AppIcon(Glyph.SEARCH,Subtle)},trailingIcon={if(query.isNotBlank())IconControl(Glyph.CLOSE,"Clear search",{query="";page=0},color=Subtle,border=Color.Transparent)},shape=RoundedCornerShape(10.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                (0..4).forEach{index->ChoiceChip(if(index==0)"All vehicles"else "${vehicleLabel(index)}",filter==index){filter=index;page=0}}
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                ChoiceChip("All statuses",statusFilter==null){statusFilter=null;page=0}
                VisitStatus.entries.forEach{status->ChoiceChip(status.name.lowercase().replaceFirstChar{it.uppercase()},statusFilter==status){statusFilter=status;page=0}}
            }
            Text("${filtered.size} records · Export includes all completed sessions",fontSize=11.sp,color=Subtle)
        }
        if(records.isEmpty()){
            Column(Modifier.fillMaxWidth().padding(vertical=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)){
                IconTile(Glyph.DATABASE,Purple,PurpleSoft,42.dp)
                Text(if(s.history.isEmpty())"No dwell sessions yet"else "No matching sessions",fontWeight=FontWeight.SemiBold,fontSize=14.sp)
                Text(if(s.history.isEmpty())"Completed vehicle visits will appear here."else "Try another search or filter.",color=Subtle,fontSize=12.sp)
            }
        } else BoxWithConstraints(Modifier.fillMaxWidth()){
            val table=maxWidth>=420.dp
            Column(verticalArrangement=Arrangement.spacedBy(0.dp)){
                if(table) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart=8.dp,topEnd=8.dp)).background(BlueSoft).padding(horizontal=9.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                    TableText("Vehicle",Modifier.weight(1f),header=true)
                    TableText("Start",Modifier.weight(1f),header=true)
                    TableText("End",Modifier.weight(1f),header=true)
                    TableText("Dwell",Modifier.weight(.8f),header=true)
                }
                records.forEachIndexed { i,v->
                    if(table) Row(Modifier.fillMaxWidth().background(if(i%2==0)White else PageBg).padding(horizontal=9.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                        TableText("${vehicleLabel(v.pitstop)}",Modifier.weight(1f))
                        Column(Modifier.weight(1f)){Text(localTime(v.start),fontSize=11.sp,color=Ink);if(!compact)Text(localDate(v.start),fontSize=10.sp,color=Subtle)}
                        Column(Modifier.weight(1f)){Text(localTime(v.end),fontSize=11.sp,color=Ink);if(!compact&&v.end!=null)Text(localDate(v.end),fontSize=10.sp,color=Subtle)}
                        TableText(if(v.status==VisitStatus.COMPLETED)shortDuration(v.dwellMs)else v.status.name.lowercase().replaceFirstChar{it.uppercase()},Modifier.weight(.8f),tint=if(v.status==VisitStatus.INTERRUPTED)Amber else if(v.status==VisitStatus.ACTIVE)Green else Ink)
                    }else Row(Modifier.fillMaxWidth().padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        IconTile(Glyph.CAR,Blue,BlueSoft,34.dp)
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                            Text("${vehicleLabel(v.pitstop)}",fontWeight=FontWeight.SemiBold,fontSize=13.sp)
                            Text("${localTime(v.start)} – ${localTime(v.end)}",fontSize=11.sp,color=Subtle)
                            if(!compact)Text(localDate(v.start),fontSize=10.sp,color=Subtle)
                        }
                        Text(if(v.status==VisitStatus.COMPLETED)shortDuration(v.dwellMs)else v.status.name.lowercase().replaceFirstChar{it.uppercase()},color=if(v.status==VisitStatus.INTERRUPTED)Amber else if(v.status==VisitStatus.ACTIVE)Green else Ink,fontWeight=FontWeight.SemiBold,fontSize=12.sp)
                    }
                    HorizontalDivider(color=Border)
                }
            }
        }
        if(!compact&&filtered.size>pageSize)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){
            TextButton(onClick={page=(current-1).coerceAtLeast(0)},enabled=current>0){Text("Previous")}
            Text("Page ${current+1} of ${lastPage+1}",color=Subtle,fontSize=12.sp)
            TextButton(onClick={page=(current+1).coerceAtMost(lastPage)},enabled=current<lastPage){Text("Next")}
        }
    }
}
@Composable private fun TableText(text:String,modifier:Modifier=Modifier,header:Boolean=false,tint:Color=Ink){Text(text,modifier.padding(end=3.dp),color=tint,fontSize=11.sp,fontWeight=if(header)FontWeight.Bold else FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis)}
@Composable private fun ChoiceChip(text:String,selected:Boolean,onClick:()->Unit){
    Surface(Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick=onClick),color=if(selected)BlueSoft else White,shape=RoundedCornerShape(8.dp),border=BorderStroke(1.dp,if(selected)Color(0xFF9CB2F8)else Border)){
        Text(text,color=if(selected)Blue else Subtle,fontSize=12.sp,fontWeight=if(selected)FontWeight.SemiBold else FontWeight.Normal,modifier=Modifier.padding(horizontal=12.dp,vertical=9.dp))
    }
}

@Composable private fun ReportPanel(s:UiState){
    val visits=s.completed()
    val counts=(1..4).map{pitstop->visits.count{it.pitstop==pitstop}}
    val largest=counts.maxOrNull()?.coerceAtLeast(1)?:1
    Panel {
        SectionTitle("Completed sessions by vehicle",Glyph.CHART)
        if(visits.isEmpty()) Text("No completed sessions to report yet.",fontSize=13.sp,color=Subtle)
        counts.forEachIndexed{index,count->
            Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Text("${vehicleLabel(index+1)}",fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                    Text("$count visits",fontSize=12.sp,color=Subtle)
                }
                Box(Modifier.fillMaxWidth().height(11.dp).clip(RoundedCornerShape(8.dp)).background(PageBg)){
                    if(count>0)Box(Modifier.fillMaxWidth(count.toFloat()/largest).fillMaxHeight().clip(RoundedCornerShape(8.dp)).background(Blue))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SettingsPanel(s:UiState,a:DashboardActions,layout:Layout){
    var draft by remember(s.settings){mutableStateOf(s.settings)}
    var roiIndex by remember(s.settings.pitstop){mutableStateOf(s.settings.pitstop-1)}
    val r=draft.regions[roiIndex]
    fun setRegion(new:Region){draft=draft.copy(regions=draft.regions.mapIndexed{i,old->if(i==roiIndex)new else old})}
    val detection:@Composable ()->Unit = {
        Panel {
            SectionTitle("Detection controls",Glyph.TARGET)
            SettingLabel("Confidence threshold","${(draft.confidence*100).toInt()}%")
            Slider(value=draft.confidence,onValueChange={draft=draft.copy(confidence=it)},valueRange=.2f.. .9f)
            Text("Minimum AI confidence needed for a vehicle detection.",fontSize=11.sp,color=Subtle)
            HorizontalDivider(color=Border)
            SettingLabel("Entry confirmation","${draft.entrySeconds} s")
            Slider(value=draft.entrySeconds.toFloat(),onValueChange={draft=draft.copy(entrySeconds=it.toInt())},valueRange=1f..10f,steps=8)
            SettingLabel("Clear confirmation","${draft.exitSeconds} s")
            Slider(value=draft.exitSeconds.toFloat(),onValueChange={draft=draft.copy(exitSeconds=it.toInt())},valueRange=1f..10f,steps=8)
            Text("The vehicle must stay present or absent for the configured time before the status changes.",fontSize=11.sp,color=Subtle)
            HorizontalDivider(color=Border)
            SectionTitle("Camera rotation",Glyph.ROTATE)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                listOf(0,90,180,270).forEach{angle->ChoiceChip("$angle°",draft.rotation==angle){draft=draft.copy(rotation=angle)}}
            }
        }
    }
    val zone:@Composable ()->Unit = {
        Panel {
            SectionTitle("Detection zone",Glyph.TARGET)
            Text("Choose a vehicle and adjust its region of interest. The vehicle's bottom center must be inside the zone.",fontSize=12.sp,color=Subtle)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){(0..3).forEach{i->ChoiceChip("${vehicleLabel(i+1)}",roiIndex==i){roiIndex=i}}}
            val frame=s.frame
            val bmp=remember(frame){frame?.asBitmap()}
            val previewRatio=frame?.let{it.width.toFloat()/it.height}?:16f/9f
            Box(Modifier.fillMaxWidth().aspectRatio(previewRatio).clip(RoundedCornerShape(9.dp)).background(Color(0xFF152740))){
                if(bmp!=null)Image(bmp,contentDescription="Current camera frame for zone calibration",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
                Canvas(Modifier.matchParentSize()){
                    val left=r.left*size.width;val top=r.top*size.height;val right=r.right*size.width;val bottom=r.bottom*size.height
                    val shade=Color(0xA9000000)
                    drawRect(shade,Offset.Zero,Size(size.width,top))
                    drawRect(shade,Offset(0f,bottom),Size(size.width,size.height-bottom))
                    drawRect(shade,Offset(0f,top),Size(left,bottom-top))
                    drawRect(shade,Offset(right,top),Size(size.width-right,bottom-top))
                    drawRect(Color(0xFFFFD166),Offset(left,top),Size(right-left,bottom-top),style=Stroke(2.5.dp.toPx()))
                }
                Box(Modifier.align(Alignment.TopStart).padding(7.dp)){StatusPill(if(bmp==null)"Zone preview (no live frame)"else "${vehicleLabel(roiIndex+1)} zone",White,Color(0xDD192942))}
            }
            SettingLabel("Horizontal bounds","${(r.left*100).toInt()}–${(r.right*100).toInt()}%")
            RangeSlider(value=r.left..r.right,onValueChange={v->if(v.endInclusive-v.start>=.05f)setRegion(r.copy(left=v.start,right=v.endInclusive))})
            SettingLabel("Vertical bounds","${(r.top*100).toInt()}–${(r.bottom*100).toInt()}%")
            RangeSlider(value=r.top..r.bottom,onValueChange={v->if(v.endInclusive-v.start>=.05f)setRegion(r.copy(top=v.start,bottom=v.endInclusive))})
            OutlinedButton(onClick={setRegion(Region())},shape=RoundedCornerShape(9.dp)){AppIcon(Glyph.REFRESH,Blue,16.dp);Spacer(Modifier.width(6.dp));Text("Reset zone")}
        }
    }
    if(layout==Layout.DESKTOP) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.Top){
        Column(Modifier.weight(1f)){detection()};Column(Modifier.weight(1f)){zone()}
    }else Column(verticalArrangement=Arrangement.spacedBy(14.dp)){detection();zone()}
    Panel {
        SectionTitle("Apply changes",Glyph.SETTINGS)
        Text(if(s.running)"Saving settings interrupts the current detection session."else "Changes are saved locally on this device.",fontSize=12.sp,color=Subtle)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically){
            OutlinedButton(onClick={draft=s.settings},enabled=draft!=s.settings,modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp)){Text("Discard")}
            Button(onClick={a.settings(draft)},enabled=s.initialized&&draft!=s.settings,modifier=Modifier.weight(1f),shape=RoundedCornerShape(10.dp)){Text("Save settings")}
        }
    }
}
@Composable private fun SettingLabel(label:String,value:String){
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(label,fontSize=13.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f));StatusPill(value,Blue,BlueSoft)
    }
}
