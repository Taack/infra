package taack.ui.dump.markdown

import groovy.transform.CompileStatic
import taack.ast.type.FieldInfo
import taack.ast.type.GetMethodReturn
import taack.ui.dsl.common.Style
import taack.ui.dsl.show.UiShowVisitor
import taack.ui.dump.Parameter

import static taack.ui.dump.markdown.RawMarkdownBlockDump.text
import static taack.ui.dump.markdown.RawMarkdownBlockDump.value

/**
 * Writes a show as a list of labeled values; actions are left out.
 */
@CompileStatic
final class RawMarkdownShowDump extends UiShowVisitor {
    private final StringBuilder out
    private final Parameter parameter

    RawMarkdownShowDump(StringBuilder out, Parameter parameter) {
        this.out = out
        this.parameter = parameter
    }

    @Override
    void visitShowEnd() { out << '\n' }

    @Override
    void visitShowFieldLabeled(Style style, FieldInfo... fields) {
        field(parameter.trField(fields), value(fields.last().value, null, parameter.lcl))
    }

    @Override
    void visitShowFieldUnLabeled(Style style, FieldInfo... fields) {
        field(null, value(fields.last().value, null, parameter.lcl))
    }

    @Override
    void visitShowFieldLabeled(Style style, GetMethodReturn methodReturn) {
        field(parameter.trField(methodReturn), value(methodReturn.value, null, parameter.lcl))
    }

    @Override
    void visitShowFieldUnLabeled(Style style, GetMethodReturn methodReturn) {
        field(null, value(methodReturn.value, null, parameter.lcl))
    }

    @Override
    void visitShowField(String i18n, FieldInfo fieldInfo, Style style) {
        field(i18n, value(fieldInfo?.value, null, parameter.lcl))
    }

    @Override
    void visitShowField(String i18n, String html, Style style) { field(i18n, text(html)) }

    @Override
    void visitShowField(String html) { field(null, text(html)) }

    @Override
    void visitShowInlineHtml(String html, String additionalCSSClass) { field(null, text(html)) }

    private void field(String label, String content) {
        if (!content) return
        out << (label ? "- **${text(label)}**: ${content}\n" : "${content}\n\n")
    }
}
