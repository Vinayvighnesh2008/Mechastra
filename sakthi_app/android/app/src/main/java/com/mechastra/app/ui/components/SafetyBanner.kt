package com.mechastra.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mechastra.app.theme.StatusRed

@Composable
fun SafetyBanner(
    title: String = "CRITICAL SAFETY PRECAUTION (LOTO)",
    warnings: List<String>,
    modifier: Modifier = Modifier
) {
    if (warnings.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFFFFF2F2), shape = RoundedCornerShape(8.dp))
            .border(1.5.dp, StatusRed, shape = RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Safety Alert",
                tint = StatusRed,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StatusRed,
                fontSize = 13.sp
            )
        }

        warnings.forEach { warning ->
            Row(
                modifier = Modifier.padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "• ",
                    color = StatusRed,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = warning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF5C0000),
                    fontSize = 13.sp
                )
            }
        }
    }
}

