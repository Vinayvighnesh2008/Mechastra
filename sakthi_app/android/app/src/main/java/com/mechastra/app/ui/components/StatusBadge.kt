package com.mechastra.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mechastra.app.theme.StatusAmber
import com.mechastra.app.theme.StatusGreen
import com.mechastra.app.theme.StatusRed

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, dotColor) = when (status.uppercase()) {
        "OPERATIONAL", "RESOLVED", "GOOD" -> Triple(Color(0xFFE8F5E9), Color(0xFF2E7D32), StatusGreen)
        "WARNING", "MONITORING", "INSPECTION_REQUIRED", "PENDING_PARTS" -> Triple(Color(0xFFFFF8E1), Color(0xFFF57F17), StatusAmber)
        else -> Triple(Color(0xFFFFEBEE), Color(0xFFC62828), StatusRed)
    }

    Row(
        modifier = modifier
            .background(bgColor, shape = RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = status.replace("_", " "),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            fontSize = 11.sp
        )
    }
}

