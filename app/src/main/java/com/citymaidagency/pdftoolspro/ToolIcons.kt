package com.citymaidagency.pdftoolspro

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.*

val Tool.icon get() = when (this) {
    Tool.VIEW -> Icons.AutoMirrored.Rounded.MenuBook
    Tool.MERGE -> Icons.AutoMirrored.Rounded.MergeType
    Tool.COMPRESS -> Icons.Rounded.Compress
    Tool.IMAGE -> Icons.Rounded.AddPhotoAlternate
    Tool.SPLIT -> Icons.Rounded.ContentCut
    Tool.JPG -> Icons.Rounded.Photo
    Tool.PNG -> Icons.Rounded.Image
    Tool.TEXT -> Icons.AutoMirrored.Rounded.TextSnippet
    Tool.CREATE -> Icons.Rounded.PostAdd
    Tool.HTML -> Icons.Rounded.Code
    Tool.EXTRACT -> Icons.Rounded.FileCopy
    Tool.REMOVE -> Icons.Rounded.DeleteOutline
    Tool.ROTATE -> Icons.AutoMirrored.Rounded.RotateRight
    Tool.REORDER -> Icons.Rounded.Reorder
    Tool.DUPLICATE -> Icons.Rounded.CopyAll
    Tool.NUMBER -> Icons.Rounded.FormatListNumbered
    Tool.WATERMARK -> Icons.AutoMirrored.Rounded.BrandingWatermark
    Tool.LOGO -> Icons.Rounded.Wallpaper
    Tool.PROTECT -> Icons.Rounded.Lock
    Tool.UNLOCK -> Icons.Rounded.LockOpen
    Tool.SCAN -> Icons.Rounded.DocumentScanner
    Tool.OCR -> Icons.Rounded.TextFields
    Tool.CROP -> Icons.Rounded.Crop
    Tool.RESIZE -> Icons.Rounded.AspectRatio
    Tool.GRAY -> Icons.Rounded.Tonality
    Tool.SIGN -> Icons.Rounded.Draw
    Tool.INFO -> Icons.Rounded.Info
    Tool.METADATA -> Icons.Rounded.EditNote
    Tool.NOTE -> Icons.AutoMirrored.Rounded.StickyNote2
    Tool.STAMP -> Icons.Rounded.Title
    Tool.FORM -> Icons.AutoMirrored.Rounded.Assignment
    Tool.HIGHLIGHT -> Icons.Rounded.Highlight
    Tool.PRINT -> Icons.Rounded.Print
    Tool.TO_JPG -> Icons.Rounded.PhotoLibrary
    Tool.TO_PNG -> Icons.Rounded.Collections
    Tool.SCALE -> Icons.Rounded.PhotoSizeSelectLarge
    Tool.SHRINK -> Icons.Rounded.PhotoSizeSelectSmall
}
