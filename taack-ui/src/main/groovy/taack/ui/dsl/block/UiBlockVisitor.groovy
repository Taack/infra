package taack.ui.dsl.block

import groovy.transform.CompileStatic
import org.codehaus.groovy.runtime.MethodClosure
import taack.ast.type.FieldInfo
import taack.ui.dsl.UiDiagramSpecifier
import taack.ui.dsl.UiFilterSpecifier
import taack.ui.dsl.UiFormSpecifier
import taack.ui.dsl.UiKanbanSpecifier
import taack.ui.dsl.UiShowSpecifier
import taack.ui.dsl.UiTableSpecifier
import taack.ui.dsl.common.Style
import taack.ui.dsl.filter.FilterLayout
import taack.ui.dsl.menu.UiMenuVisitor

/**
 * Block visitor that renders every element and writes nothing: extend it to handle only the elements a dump needs.
 */
@CompileStatic
class UiBlockVisitor extends UiMenuVisitor implements IUiBlockVisitor {
    private String explicitAjaxBlockId

    @Override
    boolean doRenderElement() {
        true
    }

    @Override
    boolean doRenderLayoutElement() {
        true
    }

    @Override
    boolean doRenderElement(String id) {
        true
    }

    @Override
    void visitBlock() {

    }

    @Override
    void visitBlockEnd() {

    }

    @Override
    void visitBlockHeader() {

    }

    @Override
    void visitBlockHeaderEnd() {

    }

    @Override
    void visitRow() {

    }

    @Override
    void visitRowEnd() {

    }

    @Override
    void visitCol(BlockSpec.Width width) {

    }

    @Override
    void visitColEnd() {

    }

    @Override
    void visitModal(boolean reloadWhenClose) {

    }

    @Override
    void visitModalEnd() {

    }

    @Override
    String getExplicitAjaxBlockId() {
        explicitAjaxBlockId
    }

    @Override
    void setExplicitAjaxBlockId(String id) {
        explicitAjaxBlockId = id
    }

    @Override
    void visitAjaxBlock(String id) {

    }

    @Override
    void visitAjaxBlockEnd() {

    }

    @Override
    void visitForm(UiFormSpecifier formSpecifier) {

    }

    @Override
    void visitShow(UiShowSpecifier uiShowSpecifier) {

    }

    @Override
    void visitTable(String id, UiTableSpecifier tableSpecifier) {

    }

    @Override
    void visitTableFilter(String id, FilterLayout layout, UiFilterSpecifier filterSpecifier, UiTableSpecifier tableSpecifier) {

    }

    @Override
    void visitDiagram(UiDiagramSpecifier diagramSpecifier) {

    }

    @Override
    void visitDiagramFilter(UiDiagramSpecifier diagramSpecifier, UiFilterSpecifier filterSpecifier) {

    }

    @Override
    void visitCloseModal(Map<String, String> idValueMap, FieldInfo[] fields) {

    }

    @Override
    void visitBlockTab(String i18n) {

    }

    @Override
    void visitBlockTabEnd() {

    }

    @Override
    void visitBlockTabs() {

    }

    @Override
    void visitBlockTabsEnd() {

    }

    @Override
    void visitBlockPoke(boolean update) {

    }

    @Override
    void visitBlockPokeEnd() {

    }

    @Override
    void visitCustom(String html, Style style) {

    }

    @Override
    void visitCloseModalAndUpdateBlock() {

    }

    @Override
    void visitCloseModalAndUpdateBlockEnd() {

    }

    @Override
    void visitHtmlBlock(String html, Style style) {

    }

    @Override
    void visitIframe(String url, String cssHeight) {

    }

    @Override
    void visitPoll(int millis, MethodClosure polledMethod) {

    }

    @Override
    void visitPollEnd() {

    }

    @Override
    Map getParameterMap() {
        null
    }

    @Override
    void setRenderTab(boolean isRender) {

    }

    @Override
    void visitBlockAccordion() {

    }

    @Override
    void visitBlockAccordionEnd() {

    }

    @Override
    void visitBlockAccordionItem(String i18n, boolean openByDefault) {

    }

    @Override
    void visitBlockAccordionItemEnd() {

    }

    @Override
    void visitBlockCard(String title, boolean hasMenu) {

    }

    @Override
    void visitBlockCardBody() {

    }

    @Override
    void visitBlockCardEnd() {

    }

    @Override
    void visitBlockScrollPanel(String maxHeight) {

    }

    @Override
    void visitBlockScrollPanelEnd() {

    }

    @Override
    void visitKanban(String id, UiKanbanSpecifier kanbanSpecifier) {

    }

    @Override
    void visitKanbanFilter(String aId, UiFilterSpecifier filterSpecifier, UiKanbanSpecifier kanbanSpecifier) {

    }

    @Override
    void visitReplaceModal() {

    }

    @Override
    void visitReplaceModalEnd() {

    }
}
