package com.codexo.notes.ui.markdown

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.codexo.notes.R
import com.codexo.notes.markdown.MarkdownParser
import com.codexo.notes.markdown.children
import com.codexo.notes.ui.openLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.LinkReferenceDefinition
import org.commonmark.node.ListBlock
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.ThematicBreak

private class PreviewScope(val style: InlineStyle, val onToggleTask: (ListItem) -> Unit)

private val LocalPreview = staticCompositionLocalOf<PreviewScope> { error("Not inside MarkdownPreview") }

private val bodyStyle = TextStyle(fontSize = 17.sp, lineHeight = 26.sp)

/**
 * Renders [source]. [onToggleTask] gets the parsed item and the text it was parsed from.
 */
@Composable
fun MarkdownPreview(
    source: String,
    onToggleTask: (source: String, item: ListItem) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    state: LazyListState = rememberLazyListState(),
    header: @Composable () -> Unit = {},
) {
    val parsed by produceState<Pair<String, List<Node>>?>(null, source) {
        value = withContext(Dispatchers.Default) {
            source to MarkdownParser.parse(source).children().filter { it !is LinkReferenceDefinition }.toList()
        }
    }
    val context = LocalContext.current
    val toggle by rememberUpdatedState(onToggleTask)
    val link = MaterialTheme.colorScheme.primary
    val scope = remember(link, context) {
        PreviewScope(
            style = InlineStyle(link, link.copy(alpha = 0.12f), context::openLink),
            onToggleTask = { item -> parsed?.let { toggle(it.first, item) } },
        )
    }

    CompositionLocalProvider(LocalPreview provides scope) {
        SelectionContainer(modifier) {
            LazyColumn(
                state = state,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "header") { header() }
                val blocks = parsed?.second.orEmpty()
                if (parsed != null && blocks.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            stringResource(R.string.nothing_to_preview),
                            style = bodyStyle,
                            color = LocalContentColor.current.copy(alpha = 0.65f),
                        )
                    }
                }
                itemsIndexed(blocks) { _, block -> Block(block) }
            }
        }
    }
}

@Composable
private fun Blocks(blocks: List<Node>, modifier: Modifier = Modifier, spacing: Int = 10) {
    Column(modifier, Arrangement.spacedBy(spacing.dp)) { blocks.forEach { Block(it) } }
}

@Composable
private fun Block(node: Node) {
    when (node) {
        is Heading -> HeadingBlock(node)
        is Paragraph -> ParagraphBlock(node)
        is ListBlock -> ListItems(node)
        is BlockQuote -> Quote(node)
        is FencedCodeBlock -> CodeBlock(node.literal)
        is IndentedCodeBlock -> CodeBlock(node.literal)
        is HtmlBlock -> CodeBlock(node.literal)
        is TableBlock -> Table(node)
        is ThematicBreak -> HorizontalDivider(
            Modifier.padding(vertical = 8.dp),
            color = LocalContentColor.current.copy(alpha = 0.25f),
        )
        else -> Blocks(node.children().toList())
    }
}

@Composable
private fun inline(node: Node) = LocalPreview.current.style.let { remember(node, it) { node.inlineText(it) } }

@Composable
private fun HeadingBlock(node: Heading) {
    val (size, line) = when (node.level) {
        1 -> 28 to 34
        2 -> 23 to 30
        3 -> 20 to 27
        else -> 17 to 24
    }
    Text(
        inline(node),
        Modifier
            .padding(top = if (node.previous == null) 0.dp else 10.dp)
            .semantics { heading() },
        fontSize = size.sp,
        lineHeight = line.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ParagraphBlock(node: Paragraph) {
    val parts = node.children().toList()
    if (parts.any { it is Image } && parts.all { it is Image || it is SoftLineBreak }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            parts.filterIsInstance<Image>().forEach { PreviewImage(it) }
        }
    } else {
        Text(inline(node), style = bodyStyle)
    }
}

@Composable
private fun PreviewImage(image: Image) {
    val style = LocalPreview.current.style
    val label = remember(image) { image.inlineText(style).text.ifEmpty { image.destination } }
    var failed by remember(image) { mutableStateOf(false) }
    // Only web images: a note must not be able to point at files on the device.
    val isWeb = image.destination.startsWith("https://", true) || image.destination.startsWith("http://", true)
    if (failed || !isWeb) {
        Text(
            stringResource(R.string.image_failed, label),
            style = bodyStyle,
            color = LocalContentColor.current.copy(alpha = 0.65f),
        )
    } else {
        AsyncImage(
            model = image.destination,
            contentDescription = label,
            onError = { failed = true },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp)),
        )
    }
}

@Composable
private fun ListItems(list: ListBlock) {
    val items = remember(list) { list.children().filterIsInstance<ListItem>().toList() }
    val first = (list as? OrderedList)?.markerStartNumber ?: 1
    Column(verticalArrangement = Arrangement.spacedBy(if (list.isTight) 4.dp else 10.dp)) {
        items.forEachIndexed { index, item ->
            val task = item.firstChild as? TaskListItemMarker
            Row {
                when {
                    task != null -> TaskCheckbox(item, task.isChecked)
                    list is BulletList -> Marker("•")
                    else -> Marker("${first + index}.")
                }
                val content = LocalContentColor.current
                CompositionLocalProvider(
                    LocalContentColor provides if (task?.isChecked == true) content.copy(alpha = 0.6f) else content,
                ) {
                    val blocks = item.children().filter { it !is TaskListItemMarker }.toList()
                    val text = blocks.firstOrNull() as? Paragraph
                    // Centers the first line on the taller checkbox.
                    val column = Modifier.weight(1f).padding(top = if (task != null) 5.dp else 0.dp)
                    if (task?.isChecked == true && text != null) {
                        Column(column, Arrangement.spacedBy(4.dp)) {
                            Text(inline(text), style = bodyStyle, textDecoration = TextDecoration.LineThrough)
                            Blocks(blocks.drop(1), spacing = 4)
                        }
                    } else {
                        Blocks(blocks, column, if (list.isTight) 4 else 10)
                    }
                }
            }
        }
    }
}

@Composable
private fun Marker(text: String) {
    DisableSelection {
        Text(
            text,
            Modifier
                .widthIn(min = 28.dp)
                .padding(end = 8.dp),
            style = bodyStyle,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun TaskCheckbox(item: ListItem, checked: Boolean) {
    val preview = LocalPreview.current
    val label = remember(item) {
        item.children().filterIsInstance<Paragraph>().firstOrNull()?.inlineText(preview.style)?.text.orEmpty()
    }
    // Tighter than 48dp so lists keep their line spacing; the row is still easy to hit.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 36.dp) {
        Checkbox(
            checked = checked,
            onCheckedChange = { preview.onToggleTask(item) },
            modifier = Modifier
                .padding(end = 4.dp)
                .semantics { contentDescription = label },
            colors = CheckboxDefaults.colors(uncheckedColor = LocalContentColor.current.copy(alpha = 0.65f)),
        )
    }
}

@Composable
private fun Quote(node: BlockQuote) {
    val bar = MaterialTheme.colorScheme.primary
    val content = LocalContentColor.current
    CompositionLocalProvider(LocalContentColor provides content.copy(alpha = content.alpha * 0.78f)) {
        Blocks(
            node.children().toList(),
            Modifier
                .drawBehind {
                    val width = 3.dp.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                    drawRect(bar, Offset(x, 0f), Size(width, size.height))
                }
                .padding(start = 16.dp),
        )
    }
}

@Composable
private fun CodeBlock(literal: String) {
    val code = literal.trimEnd('\n')
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.copy_code)
    Row(
        Modifier
            .fillMaxWidth()
            .background(LocalContentColor.current.copy(alpha = 0.07f), RoundedCornerShape(8.dp)),
    ) {
        Box(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(14.dp),
        ) {
            Text(code, fontFamily = FontFamily.Monospace, fontSize = 14.sp, lineHeight = 21.sp, softWrap = false)
        }
        IconButton(
            onClick = { scope.launch { clipboard.setClipEntry(ClipData.newPlainText(label, code).toClipEntry()) } },
        ) {
            Icon(Icons.Rounded.ContentCopy, label, Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Table(table: TableBlock) {
    val rows = remember(table) {
        table.children().flatMap { it.children() }.filterIsInstance<TableRow>()
            .map { it.children().filterIsInstance<TableCell>().toList() }.toList()
    }
    val columns = rows.maxOfOrNull { it.size } ?: return
    val line = LocalContentColor.current.copy(alpha = 0.2f)
    Box(Modifier.horizontalScroll(rememberScrollState())) {
        Layout(
            content = {
                rows.forEachIndexed { index, cells ->
                    for (column in 0 until columns) {
                        val cell = cells.getOrNull(column)
                        Box(
                            Modifier
                                .border(0.5.dp, line)
                                .background(if (index == 0) line.copy(alpha = 0.07f) else line.copy(alpha = 0f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            if (cell != null) {
                                Text(
                                    inline(cell),
                                    Modifier.fillMaxWidth(),
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = if (cell.isHeader) FontWeight.Bold else null,
                                    textAlign = when (cell.alignment) {
                                        TableCell.Alignment.CENTER -> TextAlign.Center
                                        TableCell.Alignment.RIGHT -> TextAlign.End
                                        else -> TextAlign.Start
                                    },
                                )
                            }
                        }
                    }
                }
            },
            modifier = Modifier.border(0.5.dp, line),
        ) { cells, _ ->
            val widest = 260.dp.roundToPx()
            val narrowest = 48.dp.roundToPx()
            val widths = List(columns) { column ->
                rows.indices.maxOf { cells[it * columns + column].maxIntrinsicWidth(Constraints.Infinity) }
                    .coerceIn(narrowest, widest)
            }
            val heights = rows.indices.map { row ->
                (0 until columns).maxOf { cells[row * columns + it].minIntrinsicHeight(widths[it]) }
            }
            val placeables = cells.mapIndexed { i, cell ->
                cell.measure(Constraints.fixed(widths[i % columns], heights[i / columns]))
            }
            layout(widths.sum(), heights.sum()) {
                var y = 0
                for (row in rows.indices) {
                    var x = 0
                    for (column in 0 until columns) {
                        placeables[row * columns + column].placeRelative(x, y)
                        x += widths[column]
                    }
                    y += heights[row]
                }
            }
        }
    }
}
