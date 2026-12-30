package com.looomix.zip361.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looomix.zip361.core.I18n

@Composable
fun App(state: AppState) {
    val colors = LocalAppColors.current
    val layoutDirection = if (I18n.current.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalTextInputFocusTracker provides state.textFocus,
        LocalLayoutDirection provides layoutDirection
    ) {
        Box(Modifier.fillMaxSize().background(colors.background)) {
            Column(Modifier.fillMaxSize()) {
                BrandHeader(state)
                MenuRow(state)
                Toolbar(state)
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    Sidebar(state)
                    Column(Modifier.weight(1f).fillMaxSize()) {
                        AddressRow(state)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
                        ) {
                            FileTableCard(state)
                        }
                    }
                }
            }

            // Drag-and-drop visual feedback overlay.
            if (state.dragActive && state.dialog == null && state.task == null && !state.preparing) {
                Box(
                    modifier = Modifier.fillMaxSize().background(colors.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp)
                            .background(colors.surface.copy(alpha = 0.94f), RoundedCornerShape(20.dp))
                            .border(2.dp, colors.primary, RoundedCornerShape(20.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AppLogo(60.dp)
                            Spacer(Modifier.height(14.dp))
                            Text("松开鼠标以打开或压缩", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "压缩包会直接打开；其他文件或文件夹会进入压缩设置",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // Task dialog first so confirmation dialogs always stay above it.
            state.task?.let { TaskDialog(state, it) }
            state.dialog?.let { AppDialogHost(state) }
            // Keep toasts from covering dialog footers/buttons; they will reappear after the dialog closes.
            if (state.dialog == null) ToastHost(state)
        }
    }
}