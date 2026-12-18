package taack.ui.dsl.table

import grails.util.Pair
import groovy.transform.CompileStatic
import org.codehaus.groovy.runtime.MethodClosure
import taack.ast.type.FieldInfo
import taack.ast.type.GetMethodReturn
import taack.ui.IEnumOptions
import taack.ui.dsl.common.ActionIcon
import taack.ui.dsl.common.Style
import java.text.DateFormat
import java.text.NumberFormat

/**
 * Table visitor that does nothing: extend it to handle only the elements a dump needs.
 */
@CompileStatic
class UiTableVisitor implements IUiTableVisitor {

    @Override
    void visitTable() {

    }

    @Override
    void visitTableWithoutFilter() {

    }

    @Override
    void visitTableEnd() {

    }

    @Override
    void visitHeader() {

    }

    @Override
    void visitHeaderEnd() {

    }

    @Override
    void visitColumn(Integer colSpan, Integer rowSpan) {

    }

    @Override
    void visitColumnEnd() {

    }

    @Override
    void visitRow(Style style, boolean hasChildren) {

    }

    @Override
    void visitRowEnd() {

    }

    @Override
    void visitSortableFieldHeader(String i18n, FieldInfo[] fields) {

    }

    @Override
    void visitFieldHeader(String i18n) {

    }

    @Override
    void visitFieldHeader(FieldInfo[] fields) {

    }

    @Override
    void visitRowColumn(Integer colSpan, Integer rowSpan, Style style) {

    }

    @Override
    void visitRowColumnEnd() {

    }

    @Override
    void visitRowField(FieldInfo fieldInfo, Long rowId, String format, final Style style) {

    }

    @Override
    void visitRowField(FieldInfo fieldInfo, String format, final Style style) {

    }

    @Override
    void visitRowField(GetMethodReturn fieldInfo, String format, final Style style) {

    }

    @Override
    void visitRowField(String value, final Style style) {

    }

    @Override
    void visitRowField(Number value, NumberFormat locale, final Style style) {

    }

    @Override
    void visitRowField(Date value, DateFormat locale, final Style style) {

    }

    @Override
    void visitRowFieldRaw(String value, final Style style) {

    }

    @Override
    void visitRowAction(String i18n, ActionIcon actionIcon, String key, String label) {

    }

    @Override
    void visitRowAction(String i18n, ActionIcon actionIcon, Style style, String controller, String action, Long id, Map<String, ?> params, Boolean isAjax) {

    }

    @Override
    void visitRowAction(String i18n, String controller, String action, Long id, Map<String, ?> params, Boolean isAjax) {

    }

    @Override
    void visitRowIndent(Boolean isExpended) {

    }

    @Override
    void visitRowIndentEnd() {

    }

    @Override
    void visitPaginate(Number max, Number count) {

    }

    @Override
    void setSortingOrder(Pair<String, String> sortingOrder) {

    }

    @Override
    Pair<String, String> getSortingOrder() {
        null
    }

    @Override
    void setLastReadingDate(Pair<Date, String> lastReadingDate) {

    }

    @Override
    String getLastReadingDateString() {
        null
    }

    @Override
    Date getLastReadingDate() {
        null
    }

    @Override
    String getReadingDateFieldString() {
        null
    }

    @Override
    void visitColumnSelect(String paramsKey) {

    }

    @Override
    void visitColumnSelectButton(String buttonText, String controller, String action, Map<String, ?> params, Boolean isAjax) {

    }

    @Override
    void visitColumnSelectEnd() {

    }

    @Override
    void visitRowSelect(String value, boolean isSelectable) {

    }

    @Override
    void visitTableOption(TableOption tableOption) {

    }

    @Override
    void visitRowDropAction(MethodClosure dropAction, Map<String, ? extends Serializable> parameters) {

    }

    @Override
    void visitCellDropAction(MethodClosure dropAction, Map<String, ? extends Serializable> parameters) {

    }

    @Override
    String getSelectColumnParamsKey() {
        null
    }

    @Override
    void visitRowFieldEdit(FieldInfo fieldInfo, String format, Style style, IEnumOptions eos) {

    }

    @Override
    void visitRowQuickEdit(Long id, MethodClosure apply) {

    }

    @Override
    void visitRowQuickEditEnd() {

    }
}
