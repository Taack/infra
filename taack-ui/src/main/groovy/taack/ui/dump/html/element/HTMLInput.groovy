package taack.ui.dump.html.element

import groovy.transform.CompileStatic

@CompileStatic
enum InputType {
    STRING('text'),
    DATE('date'),
    DATETIME('datetime-local'),
    EMAIL('email'),
    SUBMIT('submit'),
    CHECK('checkbox'),
    RADIO('radio'),
    PASSWD('password'),
    HIDDEN('hidden'),
    FILE('file'),
    TEXTAREA('textarea')

    InputType(String typeText) {
        this.typeText = typeText
    }

    final String typeText
}

@CompileStatic
final class HTMLInput implements IHTMLElement {


    HTMLInput(InputType inputType, Object value, String name, String placeHolder = null, boolean disabled = false, boolean readonly = false) {
        putAttr('value', inputEscape(value?.toString()))
        putAttr('type', inputType.typeText)
        if (name) putAttr('name', name)
        if (placeHolder) putAttr('placeHolder', placeHolder)
        if (readonly) putAttr('readonly', null)
        if (disabled) putAttr('disabled', null)
    }

    /** Escapes the quotes of an attribute value. The browser reads the same value back, and escaping twice changes nothing. */
    static String inputEscape(final String val) {
        val?.replace('"', '&quot;')?.replace('\'', '&#39;')
    }

    static HTMLInput inputCheck(Object value, String name, boolean checked = false, boolean disabled = false) {
        HTMLInput ret = new HTMLInput(InputType.CHECK, value, name, null, disabled)
        if (checked) ret.putAttr('checked', null)
        ret
    }

    static HTMLInput inputRadio(Object value, String name, boolean checked = false, boolean disabled = false) {
        HTMLInput ret = new HTMLInput(InputType.RADIO, value, name, null,  disabled)
        if (checked) ret.putAttr('checked', 'checked')
        ret
    }

    static HTMLInput inputSubmit(String name, String formId) {
        new HTMLInput(InputType.SUBMIT, name, null, null).builder.putAttribute('form', formId).build() as HTMLInput
    }

    @Override
    String getTag() {
        'input'
    }
}