package vn.dat.cardash

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import vn.dat.cardash.ui.CarTheme
import vn.dat.cardash.ui.LocalPalette

/** Ngăn ứng dụng: lưới mọi app. Chạm mở, giữ để xem thông tin (gỡ/tắt). */
class AppDrawerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ManHinh() }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun ManHinh() {
    val ctx = LocalContext.current
    val ds = remember { CarApps.danhSach(ctx) }
    CarTheme(Prefs.toi(ctx)) {
        val p = LocalPalette.current
        Column(Modifier.fillMaxSize().background(p.nen).padding(20.dp)) {
            Text("Tất cả ứng dụng (${ds.size}) · chạm để mở, giữ để gỡ/tắt",
                color = p.chu, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier = Modifier.fillMaxSize().padding(top = 12.dp),
            ) {
                items(ds, key = { it.goi }) { app ->
                    Column(
                        Modifier.fillMaxWidth().padding(8.dp).combinedClickable(
                            onClick = { CarApps.mo(ctx, app.goi) },
                            onLongClick = {
                                try {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.goi))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                } catch (_: Exception) {}
                            },
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val icon = CarApps.iconBitmap(ctx, app.goi, 144)
                        if (icon != null) {
                            Image(icon, app.ten, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
                        } else {
                            androidx.compose.foundation.layout.Box(
                                Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(p.the2),
                            )
                        }
                        Text(app.ten, color = p.chu, fontSize = 13.sp, maxLines = 2,
                            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
    }
}
