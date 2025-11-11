import java.io.*;
import java.util.*;

public class Pass2 {

    static final List<String> IC = new ArrayList<>();
    static final Map<Integer, Integer> SYM_ADDR = new HashMap<>();
    static final Map<Integer, Integer> LIT_ADDR = new HashMap<>();

    public static void main(String[] args) throws Exception {
        readIC();
        readSYMTAB();
        readLITTAB();

        try (BufferedWriter mc = new BufferedWriter(new FileWriter("MachineCode.txt"))) {
            for (String line : IC) {
                if (line.startsWith("(AD,"))
                    continue;
                if (line.startsWith("(DL,02)"))
                    continue;
                if (line.startsWith("(DL,01)")) {
                    String val = line.substring(line.indexOf("(C,") + 3, line.indexOf(')', line.indexOf("(C,")));
                    mc.write("00 0 " + val);
                    mc.newLine();
                    continue;
                }

                String[] toks = line.trim().split("\\s+");

                String opField = toks[0];
                String op = opField.substring(4, opField.length() - 1);
                String r = "0";
                String m = "0";

                if (toks.length >= 2 && toks[1].startsWith("(")) {

                    if (toks[1].startsWith("(S") || toks[1].startsWith("(L")) {
                        int idx = Integer.parseInt(toks[1].replaceAll("\\D+", ""));
                        m = toks[1].charAt(1) == 'S' ? String.valueOf(SYM_ADDR.get(idx))
                                : (LIT_ADDR.isEmpty() ? "0" : String.valueOf(LIT_ADDR.get(idx)));
                    } else {
                        r = toks[1].replaceAll("\\D+", "");
                    }
                }
                if (toks.length >= 3 && toks[2].startsWith("(")) {
                    if (toks[2].startsWith("(S") || toks[2].startsWith("(L")) {
                        int idx = Integer.parseInt(toks[2].replaceAll("\\D+", ""));
                        m = toks[2].charAt(1) == 'S' ? String.valueOf(SYM_ADDR.get(idx))
                                : (LIT_ADDR.isEmpty() ? "0" : String.valueOf(LIT_ADDR.get(idx)));
                    } else {
                        r = toks[2].replaceAll("\\D+", "");
                    }
                }

                // STOP has no operands → keep r=0, m=0
                if (m == null)
                    m = "0";
                mc.write(op + " " + r + " " + m);
                mc.newLine();
            }
        }

        // Also echo to console
        System.out.println("--- Machine Code ---");
        try (BufferedReader r = new BufferedReader(new FileReader("MachineCode.txt"))) {
            String l;
            while ((l = r.readLine()) != null)
                System.out.println(l);
        }
    }

    static void readIC() throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader("IC.txt"))) {
            String s;
            while ((s = br.readLine()) != null)
                if (!s.trim().isEmpty())
                    IC.add(s.trim());
        }
    }

    static void readSYMTAB() throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader("SYMTAB.txt"))) {
            String s;
            while ((s = br.readLine()) != null) {
                if (s.trim().isEmpty())
                    continue;
                String[] p = s.trim().split("\\s+");
                int idx = Integer.parseInt(p[0]);
                int addr = Integer.parseInt(p[p.length - 1]);
                SYM_ADDR.put(idx, addr);
            }
        }
    }

    static void readLITTAB() throws IOException {
        File f = new File("LITTAB.txt");
        if (!f.exists() || f.length() == 0)
            return; // treat as null
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String s;
            while ((s = br.readLine()) != null) {
                if (s.trim().isEmpty())
                    continue;
                String[] p = s.trim().split("\\s+");
                int idx = Integer.parseInt(p[0]);
                int addr = Integer.parseInt(p[p.length - 1]);
                LIT_ADDR.put(idx, addr);
            }
        }
    }
}