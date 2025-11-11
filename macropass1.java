import java.io.*;
import java.util.*;

public class macropass1 {

    public static void main(String[] args) throws IOException {
        BufferedReader br = new BufferedReader(new FileReader("minput.asm"));
        FileWriter mnt = new FileWriter("mnt.txt");
        FileWriter mdt = new FileWriter("mdt.txt");
        FileWriter kpdt = new FileWriter("kpdt.txt");
        FileWriter pnt = new FileWriter("pntab.txt");
        FileWriter ir = new FileWriter("intermediate.txt");

        LinkedHashMap<String, Integer> pntab = new LinkedHashMap<>();

        String line, macroName = null;
        int mdtp = 1, kpdtp = 0, paramNo = 1, pp = 0, kp = 0, flag = 0;

        while ((line = br.readLine()) != null) {
            line = line.trim();
            if (line.equals("")) continue;  // skip blank lines

            String[] parts = line.split(" ");
            // clean extra blanks manually
            ArrayList<String> list = new ArrayList<>();
            for (String s : parts) {
                if (!s.equals("")) list.add(s);
            }
            parts = list.toArray(new String[0]);

            // check for MACRO
            if (parts[0].equalsIgnoreCase("MACRO")) {
                flag = 1;
                line = br.readLine().trim();
                parts = line.split(" ");
                list.clear();
                for (String s : parts)
                    if (!s.equals("")) list.add(s);
                parts = list.toArray(new String[0]);

                macroName = parts[0];
                if (parts.length <= 1) {
                    mnt.write(macroName + "\t" + pp + "\t" + kp + "\t" + mdtp + "\t" + (kpdtp + 1) + "\n");
                    continue;
                }

                // process parameters
                for (int i = 1; i < parts.length; i++) {
                    String param = parts[i];

                    // remove , and &
                    param = param.replace("&", "");
                    if (param.endsWith(",")) param = param.substring(0, param.length() - 1);

                    if (param.contains("=")) {
                        kp++;
                        int eqPos = param.indexOf('=');
                        String key = param.substring(0, eqPos);
                        String val = "-";
                        if (eqPos < param.length() - 1)
                            val = param.substring(eqPos + 1);
                        kpdt.write(key + "\t" + val + "\n");
                        pntab.put(key, paramNo++);
                    } else {
                        pntab.put(param, paramNo++);
                        pp++;
                    }
                }

                mnt.write(macroName + "\t" + pp + "\t" + kp + "\t" + mdtp + "\t" + (kp == 0 ? kpdtp : kpdtp + 1) + "\n");
                kpdtp = kpdtp + kp;
            }

            else if (parts[0].equalsIgnoreCase("MEND")) {
                mdt.write(line + "\n");
                flag = kp = pp = 0;
                mdtp++;
                paramNo = 1;

                // write to PNTAB
                pnt.write(macroName + ":\t");
                for (String k : pntab.keySet()) {
                    pnt.write(k + "\t");
                }
                pnt.write("\n");
                pntab.clear();
            }

            else if (flag == 1) { // inside macro body
                for (int i = 0; i < parts.length; i++) {
                    String word = parts[i];
                    if (word.startsWith("&")) {
                        word = word.replace("&", "");
                        if (word.endsWith(",")) word = word.substring(0, word.length() - 1);
                        Integer pos = pntab.get(word);
                        if (pos != null)
                            mdt.write("(P," + pos + ")\t");
                    } else {
                        mdt.write(word + "\t");
                    }
                }
                mdt.write("\n");
                mdtp++;
            }

            else { // not a macro definition
                ir.write(line + "\n");
            }
        }

        br.close();
        mdt.close();
        mnt.close();
        ir.close();
        pnt.close();
        kpdt.close();
        System.out.println("Macro Pass1 Processing done. :)");
    }
}
