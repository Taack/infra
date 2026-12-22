package taack.utils

import groovy.transform.CompileStatic

import java.text.DecimalFormatSymbols
import java.text.ParseException
import java.util.regex.Pattern

@CompileStatic
final class DecimalInput {

    private DecimalInput() {}

    static String format(final BigDecimal value, final Locale locale) {
        value?.toPlainString()?.replace('.' as char, DecimalFormatSymbols.getInstance(locale).decimalSeparator)
    }

    static BigDecimal parse(final String text, final Locale locale) throws ParseException {
        final DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(locale)
        final String decimal = symbols.decimalSeparator.toString()
        final String grouping = symbols.groupingSeparator.toString()
        // \h covers the plain, no-break and narrow no-break spaces that group digits
        final String number = text.replaceAll('\\h', '')
        final String d = Pattern.quote(decimal)
        final String g = Pattern.quote(grouping)

        if (number ==~ /[+-]?(\d+($d\d*)?|$d\d+)/) return new BigDecimal(number.replace(decimal, '.'))
        if (number ==~ /[+-]?\d{1,3}($g\d{3})+($d\d*)?/) {
            return new BigDecimal(number.replace(grouping, '').replace(decimal, '.'))
        }
        if (grouping != '.' && number ==~ /[+-]?(\d+(\.\d*)?|\.\d+)/) return new BigDecimal(number)
        throw new ParseException("Unparseable number: \"$text\"", 0)
    }
}
