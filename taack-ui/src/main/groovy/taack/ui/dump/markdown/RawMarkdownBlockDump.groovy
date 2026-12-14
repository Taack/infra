package taack.ui.dump.markdown

import groovy.transform.CompileStatic
import org.springframework.web.util.HtmlUtils
import taack.ui.dsl.UiFilterSpecifier
import taack.ui.dsl.UiShowSpecifier
import taack.ui.dsl.UiTableSpecifier
import taack.ui.dsl.block.UiBlockVisitor
import taack.ui.dsl.common.Style
import taack.ui.dsl.filter.FilterLayout
import taack.ui.dump.Parameter
import taack.ui.dump.RawHtmlTableDump

/**
 * Writes a block as Markdown, for clients that read text, such as AI assistants. Shows become lists of labeled
 * values, tables become Markdown tables, block labels become headings. Forms, diagrams and actions are left out.
 */
@CompileStatic
final class RawMarkdownBlockDump extends UiBlockVisitor {
    private final Parameter parameter
    private final StringBuilder out = new StringBuilder()

    RawMarkdownBlockDump(Parameter parameter) {
        this.parameter = parameter
    }

    String getOutput() {
        out.toString().trim()
    }

    @Override
    void visitModal(boolean reloadWhenClose) {
        heading('#', parameter.trField(parameter.controllerName, parameter.actionName, parameter.beanId != null))
    }

    @Override
    void visitMenuLabel(String i18n) { heading('##', i18n) }

    @Override
    void visitBlockTab(String i18n) { heading('##', i18n) }

    @Override
    void visitBlockAccordionItem(String i18n, boolean openByDefault) { heading('###', i18n) }

    @Override
    void visitBlockCard(String title, boolean hasMenu) { heading('###', title) }

    @Override
    void visitShow(UiShowSpecifier showSpecifier) {
        showSpecifier?.visitShow(new RawMarkdownShowDump(out, parameter))
    }

    @Override
    void visitTable(String id, UiTableSpecifier tableSpecifier) {
        tableSpecifier.visitTableWithNoFilter(new RawMarkdownTableDump(out, parameter))
    }

    @Override
    void visitTableFilter(String id, FilterLayout layout, UiFilterSpecifier filterSpecifier, UiTableSpecifier tableSpecifier) {
        tableSpecifier.visitTable(new RawMarkdownTableDump(out, parameter))
    }

    @Override
    void visitHtmlBlock(String html, Style style) { paragraph(text(html)) }

    @Override
    void visitCustom(String html, Style style) { paragraph(text(html)) }

    private void heading(String level, String title) {
        if (title) out << "\n${level} ${text(title)}\n\n"
    }

    private void paragraph(String content) {
        if (content) out << content << '\n\n'
    }

    /**
     * Text of an HTML fragment: tags dropped, entities decoded, blanks collapsed.
     */
    static String text(String html) {
        html ? HtmlUtils.htmlUnescape(html.replaceAll('<[^>]*>', ' ')).replaceAll('\\s+', ' ').trim() : ''
    }

    /**
     * A value formatted as on the web: dates, numbers, enums and booleans follow the locale.
     */
    static String value(Object value, String format, Locale locale) {
        text(RawHtmlTableDump.dataFormat(value, format, locale))
    }
}
