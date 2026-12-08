package az.pdr.taqdiya2.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import az.pdr.taqdiya2.ui.theme.LocalIsDarkTheme
import az.pdr.taqdiya2.ui.theme.tactilePressScale

/**
 * Calm outlined action pill matching the ultra-clean 8E visual style:
 * subtle neutral tint fill, crisp visible border in both Light & Dark modes,
 * dark neutral label, and optional primary-colored icon (e.g., '+').
 */
@Composable
fun CalmOutlinedActionButton(
    text: String,
    icon: ImageVector,
    iconContentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    minHeight: Dp = 38.dp,
    horizontalPadding: Dp = 13.dp,
    verticalPadding: Dp = 7.dp
) {
    val isDark = LocalIsDarkTheme.current
    val pillShape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .heightIn(min = minHeight)
            .tactilePressScale()
            .clip(pillShape)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.44f else 0.42f),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.30f else 0.25f)
        ),
        shape = pillShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Soft tinted card action button matching Screenshot 5 primary card CTA
 * (e.g., quick buy "شراء بـ 20 د.م" or sole "احسب الثمن"):
 * gentle primary-tinted fill, subtle primary border, primary icon & bold label.
 */
@Composable
fun CalmTintedCardButton(
    text: String,
    icon: ImageVector,
    iconContentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val isDark = LocalIsDarkTheme.current
    val buttonShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 46.dp)
            .tactilePressScale()
            .clip(buttonShape)
            .clickable(onClick = onClick),
        color = accentColor.copy(alpha = if (isDark) 0.16f else 0.09f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.42f else 0.30f)),
        shape = buttonShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Calm neutral outlined card action button matching Screenshot 5 secondary card CTA
 * (e.g., secondary "احسب الثمن" alongside quick buy):
 * subtle off-surface fill, crisp neutral border, muted icon & dark neutral bold label.
 */
@Composable
fun CalmNeutralCardButton(
    text: String,
    icon: ImageVector,
    iconContentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val buttonShape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 46.dp)
            .tactilePressScale()
            .clip(buttonShape)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.30f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.85f)),
        shape = buttonShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ultra-clean item row anatomy (style 8E):
 * Start (Right in RTL): Hollow primary ring dot (○) + primary-colored bold item name.
 * End (Left in RTL): Crisp plain note/quantity/price text + thin vertical divider (|) + calm minimal Edit & Delete icons.
 */
@Composable
fun CleanShoppingItemHeaderRow(
    itemName: String,
    itemNote: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    editContentDescription: String = "تعديل الغرض",
    deleteContentDescription: String = "إزالة من القائمة",
    editTestTag: String? = null,
    deleteTestTag: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    val mutedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
    val verticalDividerColor = MaterialTheme.colorScheme.outline.copy(
        alpha = if (isDark) 0.72f else 0.78f
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Start (Right in RTL): Hollow primary ring dot + primary bold item name
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = itemName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // End (Left in RTL): Plain note + crisp balanced vertical divider + borderless Edit & Delete icons
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (itemNote.isNotBlank()) {
                Text(
                    text = itemNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.94f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(1.2.dp)
                        .height(20.dp)
                        .background(verticalDividerColor)
                )
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier
                    .size(42.dp)
                    .then(if (editTestTag != null) Modifier.testTag(editTestTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = editContentDescription,
                    tint = mutedIconColor,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier
                    .size(42.dp)
                    .then(if (deleteTestTag != null) Modifier.testTag(deleteTestTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Outlined.RemoveCircleOutline,
                    contentDescription = deleteContentDescription,
                    tint = mutedIconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Airy Karui-inspired item row for HomePrepScreen:
 * Right (RTL start): Quiet ring (○) + item name + inline quiet note text (with subtle Pin/Repeat only when active).
 * Left (RTL end): Single light overflow menu (⋮) for Edit, Pin/Unpin, and Remove.
 */
@Composable
fun CompactPrepItemRow(
    itemName: String,
    itemNote: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onTogglePinClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    isPinned: Boolean = false,
    recurrenceRule: String = "",
    editContentDescription: String = "تعديل الغرض",
    deleteContentDescription: String = "إزالة من القائمة",
    menuTestTag: String? = null,
    editTestTag: String? = null,
    deleteTestTag: String? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    val mutedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.56f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Right (RTL start): Ring + Pin (only when pinned) + Item Name + Repeat (only when active) + Quiet inline note
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .border(
                        width = 1.6.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            if (isPinned) {
                Icon(
                    imageVector = Icons.Outlined.PushPin,
                    contentDescription = "مثبت بالأعلى",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = itemName,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (recurrenceRule.isNotBlank()) {
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Outlined.Repeat,
                    contentDescription = "متكرر",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (itemNote.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = itemNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))

        // Left (RTL end): Single quiet ⋮ menu icon instead of repeated Edit + Delete icons
        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier
                    .size(36.dp)
                    .then(if (menuTestTag != null) Modifier.testTag(menuTestTag) else Modifier)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = "خيارات الغرض",
                    tint = mutedIconColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(editContentDescription) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onEditClick()
                    },
                    modifier = if (editTestTag != null) Modifier.testTag(editTestTag) else Modifier
                )
                DropdownMenuItem(
                    text = { Text(if (isPinned) "إلغاء التثبيت" else "تثبيت بالأعلى") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onTogglePinClick()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = deleteContentDescription,
                            color = MaterialTheme.colorScheme.error
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        showMenu = false
                        onDeleteClick()
                    },
                    modifier = if (deleteTestTag != null) Modifier.testTag(deleteTestTag) else Modifier
                )
            }
        }
    }
}
