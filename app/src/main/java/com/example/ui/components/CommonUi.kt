package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.IndianFormatting
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.delay

enum class BadgeTone { SUCCESS, DANGER, WARNING, INFO, NEUTRAL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FleetTopAppBar(
  title: String,
  onBack: (() -> Unit)? = null,
  actions: @Composable () -> Unit = {},
  helpTip: String? = null
) {
  var showHelp by remember { mutableStateOf(false) }

  CenterAlignedTopAppBar(
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    },
    navigationIcon = {
      if (onBack != null) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("top_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back"
          )
        }
      }
    },
    actions = {
      actions()
      if (helpTip != null) {
        IconButton(onClick = { showHelp = true }) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = "Quick help tip"
          )
        }
      }
    },
    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
      containerColor = MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.primary
    )
  )

  if (showHelp && helpTip != null) {
    AlertDialog(
      onDismissRequest = { showHelp = false },
      title = { Text(title, fontWeight = FontWeight.Bold) },
      text = { Text(helpTip, style = MaterialTheme.typography.bodyLarge) },
      confirmButton = {
        TextButton(onClick = { showHelp = false }) {
          Text("OK")
        }
      }
    )
  }
}

@Composable
fun StatusBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
  val semantic = LocalSemanticColors.current
  val (bg, fg) = when (tone) {
    BadgeTone.SUCCESS -> semantic.successContainer to semantic.success
    BadgeTone.DANGER -> semantic.dangerContainer to semantic.danger
    BadgeTone.WARNING -> semantic.warningContainer to semantic.warning
    BadgeTone.INFO -> semantic.infoContainer to semantic.info
    BadgeTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
  }
  Surface(
    color = bg,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier
  ) {
    Text(
      text = text,
      color = fg,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun SkeletonListPlaceholder(count: Int = 4, modifier: Modifier = Modifier) {
  Column(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    repeat(count) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Box(
            modifier = Modifier
              .fillMaxWidth(0.55f)
              .height(18.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
          )
          Box(
            modifier = Modifier
              .fillMaxWidth(0.85f)
              .height(14.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
          )
          Box(
            modifier = Modifier
              .fillMaxWidth(0.4f)
              .height(14.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant)
          )
        }
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  message: String,
  actionLabel: String,
  onAction: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth()
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp)
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(64.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.secondaryContainer)
      ) {
        Icon(
          imageVector = Icons.Filled.LocalShipping,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(32.dp)
        )
      }
      Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
      )
      Button(
        onClick = onAction,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.secondary,
          contentColor = MaterialTheme.colorScheme.onSecondary
        ),
        modifier = Modifier
          .height(52.dp)
          .testTag("empty_state_action_button")
      ) {
        Text(actionLabel, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
fun ErrorBanner(
  message: String,
  onRetry: (() -> Unit)? = null,
  onDismiss: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val semantic = LocalSemanticColors.current
  Surface(
    color = semantic.dangerContainer,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, semantic.danger),
    modifier = modifier.fillMaxWidth()
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      Icon(Icons.Filled.ErrorOutline, contentDescription = "Error", tint = semantic.danger)
      Spacer(Modifier.width(8.dp))
      Text(
        text = message,
        color = semantic.danger,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.weight(1f)
      )
      if (onRetry != null) {
        TextButton(onClick = onRetry) {
          Text("Retry", color = semantic.danger, fontWeight = FontWeight.Bold)
        }
      }
      IconButton(onClick = onDismiss) {
        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = semantic.danger)
      }
    }
  }
}

@Composable
fun GreenToastBanner(message: String?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
  val semantic = LocalSemanticColors.current
  LaunchedEffect(message) {
    if (message != null) {
      delay(2200L)
      onDismiss()
    }
  }
  AnimatedVisibility(
    visible = message != null,
    enter = fadeIn(),
    exit = fadeOut(),
    modifier = modifier
  ) {
    if (message != null) {
      Surface(
        color = semantic.success,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = semantic.onSuccess)
          Spacer(Modifier.width(10.dp))
          Text(
            text = message,
            color = semantic.onSuccess,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@Composable
fun ConfirmDeleteArchiveDialog(
  title: String,
  body: String,
  confirmLabel: String,
  cancelLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit
) {
  val semantic = LocalSemanticColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = { Text(body, style = MaterialTheme.typography.bodyLarge) },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(cancelLabel)
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = semantic.danger, contentColor = semantic.onDanger)
      ) {
        Text(confirmLabel)
      }
    }
  )
}

@Composable
fun SearchHeaderBar(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = { Text(placeholder) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Filled.Close, contentDescription = "Clear search")
        }
      } else {
        Icon(Icons.Filled.Mic, contentDescription = "Voice search hint", tint = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    },
    shape = RoundedCornerShape(12.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("search_input")
  )
}

@Composable
fun RequiredFieldLabel(label: String, required: Boolean = true) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    if (required) {
      Text(
        text = " *",
        color = LocalSemanticColors.current.danger,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

@Composable
fun RupeeTextField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  required: Boolean = false,
  errorText: String? = null,
  enabled: Boolean = true,
  modifier: Modifier = Modifier
) {
  Column(modifier = modifier.fillMaxWidth()) {
    RequiredFieldLabel(label, required = required)
    Spacer(Modifier.height(4.dp))
    OutlinedTextField(
      value = value,
      onValueChange = { raw ->
        val filtered = raw.filter { it.isDigit() || it == '.' }
        if (filtered.count { it == '.' } <= 1) onValueChange(filtered)
      },
      enabled = enabled,
      singleLine = true,
      prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
      isError = errorText != null,
      supportingText = {
        if (errorText != null) {
          Text(errorText, color = LocalSemanticColors.current.danger)
        } else {
          val paise = IndianFormatting.rupeesToPaise(value)
          if (paise > 0L) {
            Text(IndianFormatting.formatInr(paise), color = MaterialTheme.colorScheme.primary)
          }
        }
      },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth()
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
  label: String,
  dateString: String,
  onDateSelected: (String) -> Unit,
  required: Boolean = false,
  modifier: Modifier = Modifier
) {
  var showPicker by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth()) {
    RequiredFieldLabel(label, required = required)
    Spacer(Modifier.height(4.dp))
    OutlinedTextField(
      value = dateString,
      onValueChange = {},
      readOnly = true,
      singleLine = true,
      trailingIcon = {
        IconButton(onClick = { showPicker = true }) {
          Icon(Icons.Filled.CalendarToday, contentDescription = "Pick $label")
        }
      },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .clickable { showPicker = true }
    )
  }

  if (showPicker) {
    val initialMs = IndianFormatting.parseDateToMillis(dateString) ?: System.currentTimeMillis()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMs)
    DatePickerDialog(
      onDismissRequest = { showPicker = false },
      confirmButton = {
        TextButton(onClick = {
          state.selectedDateMillis?.let { ms ->
            onDateSelected(IndianFormatting.formatMillisToDate(ms))
          }
          showPicker = false
        }) { Text("OK") }
      },
      dismissButton = {
        TextButton(onClick = { showPicker = false }) { Text("Cancel") }
      }
    ) {
      DatePicker(state = state)
    }
  }
}

@Composable
fun PhotoAttachRow(
  label: String,
  photoUri: String,
  onPhotoPicked: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) onPhotoPicked(uri.toString())
  }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    OutlinedButton(
      onClick = {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
      },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.height(48.dp)
    ) {
      Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(if (photoUri.isBlank()) label else "Change Photo")
    }
    if (photoUri.isNotBlank()) {
      AsyncImage(
        model = photoUri,
        contentDescription = label,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(48.dp)
          .clip(RoundedCornerShape(8.dp))
      )
    }
  }
}

@Composable
fun SparklineCanvas(
  values: List<Float>,
  lineColor: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    if (values.size < 2) return@Canvas
    val minVal = values.minOrNull() ?: 0f
    val maxVal = values.maxOrNull() ?: 1f
    val span = (maxVal - minVal).takeIf { it > 0f } ?: 1f
    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
    val path = Path()
    values.forEachIndexed { idx, v ->
      val x = idx * stepX
      val y = size.height - ((v - minVal) / span) * (size.height * 0.8f) - size.height * 0.1f
      if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path = path, color = lineColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
  }
}

@Composable
fun IncomeExpenseBarChart(
  labels: List<String>,
  incomes: List<Long>,
  expenses: List<Long>,
  modifier: Modifier = Modifier
) {
  val incomeColor = LocalSemanticColors.current.success
  val expenseColor = LocalSemanticColors.current.danger

  Column(modifier = modifier.fillMaxWidth()) {
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(140.dp)
    ) {
      val count = labels.size.coerceAtLeast(1)
      val maxVal = maxOf(incomes.maxOrNull() ?: 0L, expenses.maxOrNull() ?: 0L, 1L).toFloat()
      val groupW = size.width / count
      val barW = (groupW * 0.28f).coerceAtLeast(6.dp.toPx())
      for (i in 0 until count) {
        val incH = (incomes.getOrElse(i) { 0L }.toFloat() / maxVal) * (size.height - 8.dp.toPx())
        val expH = (expenses.getOrElse(i) { 0L }.toFloat() / maxVal) * (size.height - 8.dp.toPx())
        val startX = i * groupW + groupW * 0.18f
        drawRoundRect(
          color = incomeColor,
          topLeft = Offset(startX, size.height - incH),
          size = Size(barW, incH),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
          color = expenseColor,
          topLeft = Offset(startX + barW + 4.dp.toPx(), size.height - expH),
          size = Size(barW, expH),
          cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
      }
    }
    Spacer(Modifier.height(6.dp))
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth()
    ) {
      labels.forEach { lbl ->
        Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun CategoryDonutChart(
  slices: List<Pair<String, Long>>,
  modifier: Modifier = Modifier
) {
  val palette = listOf(
    MaterialTheme.colorScheme.primary,
    MaterialTheme.colorScheme.secondary,
    LocalSemanticColors.current.info,
    LocalSemanticColors.current.warning,
    LocalSemanticColors.current.success,
    LocalSemanticColors.current.danger
  )
  val total = slices.sumOf { it.second }.coerceAtLeast(1L).toFloat()

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    modifier = modifier.fillMaxWidth()
  ) {
    Canvas(modifier = Modifier.size(110.dp)) {
      var startAngle = -90f
      val strokeW = 20.dp.toPx()
      slices.forEachIndexed { idx, (_, amount) ->
        val sweep = (amount.toFloat() / total) * 360f
        drawArc(
          color = palette[idx % palette.size],
          startAngle = startAngle,
          sweepAngle = sweep,
          useCenter = false,
          style = Stroke(width = strokeW)
        )
        startAngle += sweep
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
      slices.take(5).forEachIndexed { idx, (label, amount) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(CircleShape)
              .background(palette[idx % palette.size])
          )
          Spacer(Modifier.width(8.dp))
          Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
          Text(IndianFormatting.formatInr(amount), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
