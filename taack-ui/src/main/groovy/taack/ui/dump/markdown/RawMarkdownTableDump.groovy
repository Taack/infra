package taack.ui.dump.markdown

import groovy.transform.CompileStatic
import taack.ast.type.FieldInfo
import taack.ast.type.GetMethodReturn
import taack.ui.IEnumOptions
import taack.ui.dsl.common.ActionIcon
import taack.ui.dsl.common.Style
import taack.ui.dsl.table.UiTableVisitor
import taack.ui.dump.Parameter

import java.text.DateFormat
import java.text.NumberFormat

import static taack.ui.dump.markdown.RawMarkdownBlockDump.text
import static taack.ui.dump.markdown.RawMarkdownBlockDump.value

/**
 * Writes a table as a Markdown table: the header row first, then one row per table row. The fields of a column
 * share its cell, separated by slashes. Text links keep their text; of the icon actions, only the show action is kept,
 * as the id of the object it shows.
 */
@CompileStatic
final class RawMarkdownTableDump extends UiTableVisitor {
    private static final String CELL_SEPARATOR = ' / '
    private static final int ALL_ROWS = -1

    private final StringBuilder out
    private final Parameter parameter
    private final List<List<String>> rows = []
    private List<String> row
    private List<String> cell
    private String pagination

    RawMarkdownTableDump(StringBuilder out, Parameter parameter) {
        this.out = out
        this.parameter = parameter
    }

    @Override
    void visitHeader() { row = [] }

    @Override
    void visitHeaderEnd() { rows << row }

    @Override
    void visitRow(Style style, boolean hasChildren) { row = [] }

    @Override
    void visitRowEnd() { rows << row }

    @Override
    void visitColumn(Integer colSpan, Integer rowSpan) { cell = [] }

    @Override
    void visitColumnEnd() { endCell() }

    @Override
    void visitRowColumn(Integer colSpan, Integer rowSpan, Style style) { cell = [] }

    @Override
    void visitRowColumnEnd() { endCell() }

    @Override
    void visitSortableFieldHeader(String i18n, FieldInfo[] fields) { add(i18n ?: parameter.trField(fields)) }

    @Override
    void visitFieldHeader(String i18n) { add(i18n) }

    @Override
    void visitFieldHeader(FieldInfo[] fields) { add(parameter.trField(fields)) }

    @Override
    void visitRowField(FieldInfo fieldInfo, Long rowId, String format, Style style) { add(value(fieldInfo?.value, format, parameter.lcl)) }

    @Override
    void visitRowField(FieldInfo fieldInfo, String format, Style style) { add(value(fieldInfo?.value, format, parameter.lcl)) }

    @Override
    void visitRowField(GetMethodReturn methodReturn, String format, Style style) { add(value(methodReturn?.value, format, parameter.lcl)) }

    @Override
    void visitRowField(String html, Style style) { add(html) }

    @Override
    void visitRowField(Number number, NumberFormat numberFormat, Style style) { add(number != null ? numberFormat.format(number) : null) }

    @Override
    void visitRowField(Date date, DateFormat dateFormat, Style style) { add(date ? dateFormat.format(date) : null) }

    @Override
    void visitRowFieldRaw(String html, Style style) { add(html) }

    @Override
    void visitRowFieldEdit(FieldInfo fieldInfo, String format, Style style, IEnumOptions eos) { add(value(fieldInfo?.value, format, parameter.lcl)) }

    @Override
    void visitRowAction(String linkText, String controller, String action, Long id, Map<String, ?> params, Boolean isAjax) { add(linkText) }

    // The id of the object a row shows lets the reader ask for that object.
    @Override
    void visitRowAction(String i18n, ActionIcon actionIcon, Style style, String controller, String action, Long id, Map<String, ?> params, Boolean isAjax) {
        // The table DSL passes the id in the params.
        Object objectId = id ?: params?.get('id')
        if (objectId && actionIcon?.src == ActionIcon.SHOW.src) add("#${objectId}")
    }

    @Override
    void visitPaginate(Number max, Number count) {
        if (max != ALL_ROWS && count > max) pagination = "(${max} of ${count} rows)"
    }

    @Override
    void visitTableEnd() {
        int width = rows ? rows*.size().max() : 0
        if (!width) return
        rows.eachWithIndex { List<String> r, int i ->
            out << '| ' << (0..<width).collect { int c -> c < r.size() ? r[c] : '' }.join(' | ') << ' |\n'
            if (i == 0) out << '|' << ('---|' * width) << '\n'
        }
        if (pagination) out << pagination << '\n'
        out << '\n'
    }

    // Outside a column, each field is a cell of its own.
    private void add(String html) {
        String content = text(html).replace('|', '\\|')
        if (cell != null) cell << content
        else row?.add(content)
    }

    private void endCell() {
        row?.add(cell.findAll().join(CELL_SEPARATOR))
        cell = null
    }
}
