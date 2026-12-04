package com.hamxlate;

/**
 * One output column. {@code output} is the header written to the result; {@code input} names the
 * source column in the uploaded file and defaults to {@code output} when omitted.
 */
record ColumnMapping(String output, String input) {
    ColumnMapping {
        if (output == null || output.isEmpty()) {
            throw new IllegalArgumentException("Each output column needs a non-empty \"output\" name");
        }
    }

    String inputName() {
        return input == null ? output : input;
    }
}
