package com.bornomala.keyboard;

/**
 * Small arithmetic evaluator for the in-keyboard calculator panel.
 * Supports + - * / % ^, parentheses, decimals and unary minus.
 * Pure Java so it can be unit-tested on a desktop JVM.
 */
public final class Calculator {

    private Calculator() { }

    public static final class CalcException extends Exception {
        CalcException(String msg) { super(msg); }
    }

    private String s;
    private int pos;

    public static double evaluate(String expr) throws CalcException {
        if (expr == null) throw new CalcException("Empty");
        Calculator c = new Calculator();
        c.s = expr.replace("×", "*").replace("÷", "/")
                  .replace("−", "-").replace(",", "").replace(" ", "");
        // Bangla digits -> Latin.
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < c.s.length(); i++) {
            char ch = c.s.charAt(i);
            if (ch >= '\u09E6' && ch <= '\u09EF') sb.append((char) ('0' + ch - '\u09E6'));
            else sb.append(ch);
        }
        c.s = sb.toString();
        if (c.s.length() == 0) throw new CalcException("Empty");
        c.pos = 0;
        double v = c.parseExpr();
        if (c.pos != c.s.length()) throw new CalcException("Bad expression");
        if (Double.isNaN(v) || Double.isInfinite(v)) throw new CalcException("Not a number");
        return v;
    }

    private char peek() {
        return pos < s.length() ? s.charAt(pos) : '\0';
    }

    private double parseExpr() throws CalcException {
        double v = parseTerm();
        while (peek() == '+' || peek() == '-') {
            char op = s.charAt(pos++);
            double rhs = parseTerm();
            v = op == '+' ? v + rhs : v - rhs;
        }
        return v;
    }

    private double parseTerm() throws CalcException {
        double v = parseFactor();
        while (peek() == '*' || peek() == '/' || peek() == '%') {
            char op = s.charAt(pos++);
            double rhs = parseFactor();
            if (op == '*') v = v * rhs;
            else if (op == '/') {
                if (rhs == 0) throw new CalcException("Divide by zero");
                v = v / rhs;
            } else {
                if (rhs == 0) throw new CalcException("Divide by zero");
                v = v % rhs;
            }
        }
        return v;
    }

    private double parseFactor() throws CalcException {
        double base = parseUnary();
        if (peek() == '^') {
            pos++;
            double exp = parseFactor(); // right-associative
            return Math.pow(base, exp);
        }
        return base;
    }

    private double parseUnary() throws CalcException {
        if (peek() == '-') { pos++; return -parseUnary(); }
        if (peek() == '+') { pos++; return parseUnary(); }
        return parseAtom();
    }

    private double parseAtom() throws CalcException {
        if (peek() == '(') {
            pos++;
            double v = parseExpr();
            if (peek() != ')') throw new CalcException("Missing )");
            pos++;
            return v;
        }
        int start = pos;
        boolean dot = false;
        while (pos < s.length()) {
            char ch = s.charAt(pos);
            if (ch >= '0' && ch <= '9') pos++;
            else if (ch == '.' && !dot) { dot = true; pos++; }
            else break;
        }
        if (start == pos) throw new CalcException("Number expected");
        try {
            return Double.parseDouble(s.substring(start, pos));
        } catch (NumberFormatException e) {
            throw new CalcException("Bad number");
        }
    }

    /** Format a result without a trailing ".0" and without float noise. */
    public static String format(double v) {
        if (v == Math.floor(v) && Math.abs(v) < 1e15) {
            return String.valueOf((long) v);
        }
        String out = String.format(java.util.Locale.US, "%.10f", v);
        out = out.replaceAll("0+$", "").replaceAll("\\.$", "");
        return out;
    }
}
