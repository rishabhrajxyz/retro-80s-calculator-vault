package com.example.vault.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.example.vault.VaultSectionIcon

/**
 * Lightweight, crisp vector icons for the Hidden Vault so we keep APK size minimal
 * without adding material-icons-extended.
 */
object VaultIcons {
  val ShieldLock: ImageVector by lazy {
    icon24("ShieldLock") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 2.5f)
        lineTo(19.5f, 5.5f)
        verticalLineTo(11.5f)
        curveTo(19.5f, 16.5f, 16.3f, 20.4f, 12f, 22f)
        curveTo(7.7f, 20.4f, 4.5f, 16.5f, 4.5f, 11.5f)
        verticalLineTo(5.5f)
        close()
      }
      path(fill = SolidColor(Color.White)) {
        moveTo(12f, 9f)
        curveTo(10.9f, 9f, 10f, 9.9f, 10f, 11f)
        curveTo(10f, 11.8f, 10.5f, 12.5f, 11.2f, 12.8f)
        verticalLineTo(15.5f)
        horizontalLineTo(12.8f)
        verticalLineTo(12.8f)
        curveTo(13.5f, 12.5f, 14f, 11.8f, 14f, 11f)
        curveTo(14f, 9.9f, 13.1f, 9f, 12f, 9f)
        close()
      }
    }
  }

  val Photo: ImageVector by lazy {
    icon24("Photo") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4f, 5f)
        horizontalLineTo(20f)
        verticalLineTo(19f)
        horizontalLineTo(4f)
        close()
      }
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4.5f, 16.5f)
        lineTo(9.5f, 11.5f)
        lineTo(13.5f, 15.5f)
        lineTo(16.5f, 12.5f)
        lineTo(19.5f, 15.5f)
      }
      path(fill = SolidColor(Color.White)) {
        moveTo(15.5f, 8.5f)
        arcToRelative(1.3f, 1.3f, 0f, true, true, -2.6f, 0f)
        arcToRelative(1.3f, 1.3f, 0f, true, true, 2.6f, 0f)
      }
    }
  }

  val Video: ImageVector by lazy {
    icon24("Video") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3.5f, 6.5f)
        horizontalLineTo(15.5f)
        verticalLineTo(17.5f)
        horizontalLineTo(3.5f)
        close()
      }
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(15.5f, 10f)
        lineTo(20.5f, 7f)
        verticalLineTo(17f)
        lineTo(15.5f, 14f)
        close()
      }
    }
  }

  val Document: ImageVector by lazy {
    icon24("Document") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(6f, 3f)
        horizontalLineTo(14f)
        lineTo(18.5f, 7.5f)
        verticalLineTo(21f)
        horizontalLineTo(6f)
        close()
      }
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(9f, 12f)
        horizontalLineTo(15.5f)
        moveTo(9f, 16f)
        horizontalLineTo(13.5f)
      }
    }
  }

  val Audio: ImageVector by lazy {
    icon24("Audio") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(9.5f, 17f)
        verticalLineTo(6.5f)
        lineTo(19f, 4.5f)
        verticalLineTo(15f)
      }
      path(fill = SolidColor(Color.White)) {
        moveTo(9.5f, 17.5f)
        arcToRelative(2.3f, 2.3f, 0f, true, true, -4.6f, 0f)
        arcToRelative(2.3f, 2.3f, 0f, true, true, 4.6f, 0f)
        moveTo(19f, 15.5f)
        arcToRelative(2.3f, 2.3f, 0f, true, true, -4.6f, 0f)
        arcToRelative(2.3f, 2.3f, 0f, true, true, 4.6f, 0f)
      }
    }
  }

  val Note: ImageVector by lazy {
    icon24("Note") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(5f, 4f)
        horizontalLineTo(19f)
        verticalLineTo(16f)
        lineTo(15f, 20f)
        horizontalLineTo(5f)
        close()
      }
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(8.5f, 9f)
        horizontalLineTo(15.5f)
        moveTo(8.5f, 13f)
        horizontalLineTo(13f)
      }
    }
  }

  val Folder: ImageVector by lazy {
    icon24("Folder") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3.5f, 6f)
        horizontalLineTo(9.5f)
        lineTo(11.5f, 8.5f)
        horizontalLineTo(20.5f)
        verticalLineTo(18.5f)
        horizontalLineTo(3.5f)
        close()
      }
    }
  }

  val Key: ImageVector by lazy {
    icon24("Key") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(11f, 12f)
        arcToRelative(3.5f, 3.5f, 0f, true, true, -7f, 0f)
        arcToRelative(3.5f, 3.5f, 0f, true, true, 7f, 0f)
        moveTo(11f, 12f)
        horizontalLineTo(20.5f)
        moveTo(17.5f, 12f)
        verticalLineTo(15f)
        moveTo(20.5f, 12f)
        verticalLineTo(14.5f)
      }
    }
  }

  val Download: ImageVector by lazy {
    icon24("Download") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 4f)
        verticalLineTo(15f)
        moveTo(7.5f, 11f)
        lineTo(12f, 15.5f)
        lineTo(16.5f, 11f)
        moveTo(5f, 19.5f)
        horizontalLineTo(19f)
      }
    }
  }

  val Sort: ImageVector by lazy {
    icon24("Sort") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(4f, 7f)
        horizontalLineTo(20f)
        moveTo(6.5f, 12f)
        horizontalLineTo(17.5f)
        moveTo(9.5f, 17f)
        horizontalLineTo(14.5f)
      }
    }
  }

  val MoveFolder: ImageVector by lazy {
    icon24("MoveFolder") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3.5f, 6f)
        horizontalLineTo(9.5f)
        lineTo(11.5f, 8.5f)
        horizontalLineTo(20.5f)
        verticalLineTo(18.5f)
        horizontalLineTo(3.5f)
        close()
        moveTo(10f, 13.5f)
        horizontalLineTo(15.5f)
        moveTo(13.5f, 11.5f)
        lineTo(15.5f, 13.5f)
        lineTo(13.5f, 15.5f)
      }
    }
  }

  val Pause: ImageVector by lazy {
    icon24("Pause") {
      path(fill = SolidColor(Color.White)) {
        moveTo(6.5f, 5f)
        horizontalLineTo(10f)
        verticalLineTo(19f)
        horizontalLineTo(6.5f)
        close()
        moveTo(14f, 5f)
        horizontalLineTo(17.5f)
        verticalLineTo(19f)
        horizontalLineTo(14f)
        close()
      }
    }
  }

  val Backspace: ImageVector by lazy {
    icon24("Backspace") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(9f, 6f)
        horizontalLineTo(20f)
        verticalLineTo(18f)
        horizontalLineTo(9f)
        lineTo(4f, 12f)
        close()
        moveTo(12f, 9.5f)
        lineTo(16.5f, 14.5f)
        moveTo(16.5f, 9.5f)
        lineTo(12f, 14.5f)
      }
    }
  }

  val Fingerprint: ImageVector by lazy {
    icon24("Fingerprint") {
      path(
        stroke = SolidColor(Color.White),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(12f, 11f)
        verticalLineTo(15.5f)
        moveTo(9f, 11.5f)
        curveTo(9f, 9.8f, 10.3f, 8.5f, 12f, 8.5f)
        curveTo(13.7f, 8.5f, 15f, 9.8f, 15f, 11.5f)
        verticalLineTo(15f)
        curveTo(15f, 16.8f, 14.3f, 18.4f, 13.2f, 19.6f)
        moveTo(6.5f, 12.5f)
        verticalLineTo(11.5f)
        curveTo(6.5f, 8.5f, 9f, 6f, 12f, 6f)
        curveTo(15f, 6f, 17.5f, 8.5f, 17.5f, 11.5f)
        verticalLineTo(14.5f)
        curveTo(17.5f, 16.5f, 17f, 18.2f, 16f, 19.8f)
        moveTo(9.2f, 15.2f)
        curveTo(9.2f, 17.2f, 8.6f, 18.8f, 7.6f, 20f)
        moveTo(5f, 7.5f)
        curveTo(6.6f, 5f, 9.1f, 3.5f, 12f, 3.5f)
        curveTo(14.9f, 3.5f, 17.4f, 5f, 19f, 7.5f)
      }
    }
  }

  fun forSection(type: VaultSectionIcon): ImageVector =
    when (type) {
      VaultSectionIcon.PHOTOS -> Photo
      VaultSectionIcon.VIDEOS -> Video
      VaultSectionIcon.DOCUMENTS -> Document
      VaultSectionIcon.AUDIO -> Audio
      VaultSectionIcon.NOTES -> Note
      VaultSectionIcon.OTHER -> Folder
      VaultSectionIcon.CUSTOM -> Folder
    }

  private fun icon24(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
      name = name,
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply(block).build()
}
