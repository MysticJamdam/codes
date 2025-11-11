import java.io.*;
import java.util.*;

public class Pass1 {

    // ----- Data structures -----
    static class Symbol {
        String name;
        int address; // -1 if not yet known

        Symbol(String n, int a) {
            name = n;
            address = a;
        }
    }

    static class Literal {
        String text; // like ='5'
        int address; // -1 until assigned at LTORG/END

        Literal(String t) {
            text = normalizeQuote(t);
            address = -1;
        }
    }

    // ----- Tables -----
    static final Map<String, String[]> OPTAB = new LinkedHashMap<>();
    static final Map<String, Integer> REGTAB = new LinkedHashMap<>();
    static final Map<String, Integer> CONDTAB = new LinkedHashMap<>();

    static {
        // Mnemonics: {Class, Code}
        OPTAB.put("STOP", new String[] { "IS", "00" });
        OPTAB.put("ADD", new String[] { "IS", "01" });
        OPTAB.put("SUB", new String[] { "IS", "02" });
        OPTAB.put("MULT", new String[] { "IS", "03" });
        OPTAB.put("MOVER", new String[] { "IS", "04" });
        OPTAB.put("MOVEM", new String[] { "IS", "05" });
        OPTAB.put("COMP", new String[] { "IS", "06" });
        OPTAB.put("BC", new String[] { "IS", "07" });
        OPTAB.put("DIV", new String[] { "IS", "08" });
        OPTAB.put("READ", new String[] { "IS", "09" });
        OPTAB.put("PRINT", new String[] { "IS", "10" });

        OPTAB.put("START", new String[] { "AD", "01" });
        OPTAB.put("END", new String[] { "AD", "02" });
        OPTAB.put("ORIGIN", new String[] { "AD", "03" });
        OPTAB.put("EQU", new String[] { "AD", "04" });
        OPTAB.put("LTORG", new String[] { "AD", "05" });

        OPTAB.put("DC", new String[] { "DL", "01" });
        OPTAB.put("DS", new String[] { "DL", "02" });

        REGTAB.put("AREG", 1);
        REGTAB.put("BREG", 2);
        REGTAB.put("CREG", 3);
        REGTAB.put("DREG", 4);

        CONDTAB.put("LT", 1);
        CONDTAB.put("LE", 2);
        CONDTAB.put("EQ", 3);
        CONDTAB.put("GT", 4);
        CONDTAB.put("GE", 5);
        CONDTAB.put("ANY", 6);
    }

    // ----- Pass 1 state -----
    static final List<String> IC = new ArrayList<>();
    static final List<Symbol> SYMTAB = new ArrayList<>();
    static final List<Literal> LITTAB = new ArrayList<>();
    static final List<Integer> POOLTAB = new ArrayList<>(); // 1-based LITTAB indices for pool starts

    // helpers: name/text -> 1-based index
    static int symIndex(String name) {
        for (int i = 0; i < SYMTAB.size(); i++)
            if (SYMTAB.get(i).name.equals(name))
                return i + 1;
        SYMTAB.add(new Symbol(name, -1));
        return SYMTAB.size();
    }

    static int litIndex(String text) {
        text = normalizeQuote(text);
        for (int i = 0; i < LITTAB.size(); i++)
            if (LITTAB.get(i).text.equals(text))
                return i + 1;
        if (POOLTAB.isEmpty() || POOLTAB.get(POOLTAB.size() - 1) == LITTAB.size() + 1) {
        } else if (LITTAB.isEmpty()) {
            POOLTAB.add(1);
        }
        if (POOLTAB.isEmpty())
            POOLTAB.add(1);
        LITTAB.add(new Literal(text));
        return LITTAB.size();
    }

    static void defineSymbol(String name, int addr) {
        int idx = -1;
        for (int i = 0; i < SYMTAB.size(); i++)
            if (SYMTAB.get(i).name.equals(name)) {
                idx = i;
                break;
            }
        if (idx == -1)
            SYMTAB.add(new Symbol(name, addr));
        else
            SYMTAB.get(idx).address = addr;
    }

    static int evalExpr(String expr) { // supports: CONST | SYM | SYM+CONST | SYM-CONST
        expr = expr.replace(" ", "");
        int plus = expr.indexOf('+');
        int minus = expr.indexOf('-');
        if (plus < 0 && minus < 0) {
            if (isNumber(expr))
                return Integer.parseInt(expr);
            // symbol value
            int idx = symIndex(expr);
            return SYMTAB.get(idx - 1).address;
        }
        char op = (plus >= 0) ? '+' : '-';
        int pos = (plus >= 0) ? plus : minus;
        String left = expr.substring(0, pos);
        String right = expr.substring(pos + 1);
        int base = isNumber(left) ? Integer.parseInt(left) : SYMTAB.get(symIndex(left) - 1).address;
        int off = Integer.parseInt(right);
        return (op == '+') ? base + off : base - off;
    }

    static boolean isNumber(String s) {
        return s.matches("\\d+");
    }

    static String normalizeQuote(String s) {
        return s.replace('‘', '\'').replace('’', '\'');
    }

    public static void main(String[] args) throws Exception {
        // read source.asm via BufferedReader (no CLI args)
        try (BufferedReader br = new BufferedReader(new FileReader("input.asm"))) {
            int LC = 0;
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty() || line.trim().startsWith(";"))
                    continue;
                line = normalizeQuote(line.trim());
                String[] parts = line.split("\\s+");
                String label = null, op = null, op1 = null, op2 = null;

                if (parts.length == 4) {
                    label = parts[0];
                    op = parts[1];
                    op1 = parts[2];
                    op2 = parts[3];
                } else if (parts.length == 3) {
                    if (OPTAB.containsKey(parts[0])) {
                        op = parts[0];
                        op1 = parts[1];
                        op2 = parts[2];
                    } else {
                        label = parts[0];
                        op = parts[1];
                        op1 = parts[2];
                    }
                } else if (parts.length == 2) {
                    op = parts[0];
                    op1 = parts[1];
                } else {
                    op = parts[0];
                }

                String[] info = OPTAB.get(op);
                if (info == null)
                    throw new RuntimeException("Unknown opcode: " + op);

                // Label definition (except EQU)
                if (label != null && !"EQU".equals(op))
                    defineSymbol(label, LC);

                switch (info[0]) {
                    case "AD": {
                        if ("START".equals(op)) {
                            LC = Integer.parseInt(op1);
                            IC.add("(AD,01) (C," + op1 + ")");
                        } else if ("END".equals(op) || "LTORG".equals(op)) {
                            // assign literal pool
                            if (!LITTAB.isEmpty()) {
                                for (Literal lit : LITTAB) {
                                    if (lit.address == -1) {
                                        lit.address = LC++;
                                    }
                                }
                                // record start only once per program (already recorded when first literal
                                // added)
                            }
                            IC.add("(AD," + info[1] + ")");
                        } else if ("ORIGIN".equals(op)) {
                            int val = evalExpr(op1);
                            LC = val;
                            IC.add("(AD,03) (C," + val + ")");
                        } else if ("EQU".equals(op)) {
                            // label is required: label EQU expr
                            int val = evalExpr(op1);
                            defineSymbol(label, val);
                            IC.add("(AD,04) (C," + val + ")");
                        }
                        break;
                    }
                    case "DL": {
                        if ("DS".equals(op)) {
                            int size = Integer.parseInt(op1);
                            IC.add("(DL,02) (C," + size + ")");
                            LC += size;
                        } else if ("DC".equals(op)) {
                            String val = op1.replace("'", "");
                            IC.add("(DL,01) (C," + val + ")");
                            LC += 1;
                        }
                        break;
                    }
                    case "IS": {
                        String opIC = "(IS," + info[1] + ")";
                        String regIC = "";
                        String memIC = "";

                        if ("BC".equals(op)) { // BC cond label
                            if (CONDTAB.containsKey(op1))
                                regIC = "(" + CONDTAB.get(op1) + ")";
                            else
                                throw new RuntimeException("BC needs condition code");
                            if (op2 != null) {
                                if (op2.startsWith("='")) {
                                    int li = litIndex(op2);
                                    memIC = "(L," + li + ")";
                                } else {
                                    int si = symIndex(op2);
                                    memIC = "(S," + si + ")";
                                }
                            }
                        } else if ("READ".equals(op) || "PRINT".equals(op) || "STOP".equals(op)) {
                            if ("STOP".equals(op)) {
                                // no operands
                            } else {
                                if (op1 != null) {
                                    if (op1.startsWith("='")) {
                                        int li = litIndex(op1);
                                        memIC = "(L," + li + ")";
                                    } else {
                                        int si = symIndex(op1);
                                        memIC = "(S," + si + ")";
                                    }
                                }
                            }
                        } else {
                            // typical: OPC REG SYMBOL/LITERAL
                            if (op1 != null && REGTAB.containsKey(op1))
                                regIC = "(" + REGTAB.get(op1) + ")";
                            if (op2 != null) {
                                if (op2.startsWith("='")) {
                                    int li = litIndex(op2);
                                    memIC = "(L," + li + ")";
                                } else {
                                    int si = symIndex(op2);
                                    memIC = "(S," + si + ")";
                                }
                            } else if (op1 != null && !REGTAB.containsKey(op1)) {
                                // single-operand IS with symbol
                                int si = symIndex(op1);
                                memIC = "(S," + si + ")";
                            }
                        }

                        IC.add(opIC + (regIC.isEmpty() ? "" : " " + regIC) + (memIC.isEmpty() ? "" : " " + memIC));
                        LC += 1;
                        break;
                    }
                }
            }
        }

        // ----- Write outputs -----
        writeList("IC.txt", IC);

        // SYMTAB: index, name, address
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("SYMTAB.txt"))) {
            for (int i = 0; i < SYMTAB.size(); i++) {
                Symbol s = SYMTAB.get(i);
                bw.write((i + 1) + "\t" + s.name + "\t" + s.address + "\n");
            }
        }

        // LITTAB: if empty, file stays empty (PassTwo treats as null)
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("LITTAB.txt"))) {
            for (int i = 0; i < LITTAB.size(); i++) {
                Literal l = LITTAB.get(i);
                bw.write((i + 1) + "\t" + l.text + "\t" + l.address + "\n");
            }
        }

        // POOLTAB: write pool starts (1-based). If none → empty (null)
        try (BufferedWriter bw = new BufferedWriter(new FileWriter("POOLTAB.txt"))) {
            for (int start : POOLTAB)
                bw.write(start + "\n");
        }

        // Also echo to console (with nulls)
        System.out.println("--- Intermediate Code (IC) ---");
        for (String s : IC)
            System.out.println(s);

        System.out.println("\n--- SYMTAB (index name addr) ---");
        for (int i = 0; i < SYMTAB.size(); i++) {
            Symbol s = SYMTAB.get(i);
            System.out.printf("%2d) %-10s %d%n", i + 1, s.name, s.address);
        }

        System.out.println("\n--- LITTAB ---");
        if (LITTAB.isEmpty())
            System.out.println("null");
        else
            for (int i = 0; i < LITTAB.size(); i++) {
                Literal l = LITTAB.get(i);
                System.out.printf("%2d) %-6s %d%n", i + 1, l.text, l.address);
            }

        System.out.println("\n--- POOLTAB ---");
        if (POOLTAB.isEmpty())
            System.out.println("null");
        else
            System.out.println(POOLTAB);
    }

    static void writeList(String filename, List<String> list) throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(filename))) {
            for (String s : list) {
                bw.write(s);
                bw.newLine();
            }
        }
    }
}