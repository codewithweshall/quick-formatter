package com.vishal.formatter.utils;

public class FormatterUtility {

    /**
     * Safely extract error message from exception
     * @param e The exception to extract message from
     * @return Error message string or generic message if null
     */
    public  static String getErrorMessage(Exception e) {
        if (e == null) {
            return "Unknown error";
        }

        String message = e.getMessage();
        if (message != null && !message.isEmpty()) {
            return message;
        }

        if (e.getCause() != null) {
            return getErrorMessage((Exception) e.getCause());
        }

        return e.getClass().getSimpleName();
    }
}
