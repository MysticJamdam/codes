import java.io.*;
import java.util.*;

public class macropass2 {
    public static void main(String[] args) throws IOException {

        BufferedReader mnt = new BufferedReader(new FileReader("mnt.txt"));
        BufferedReader mdt = new BufferedReader(new FileReader("mdt.txt"));
        BufferedReader kpdt = new BufferedReader(new FileReader("kpdt.txt"));
        BufferedReader ir = new BufferedReader(new FileReader("intermediate.txt"));
        BufferedReader pnt = new BufferedReader(new FileReader("pntab.txt"));
        FileWriter output = new FileWriter("expanded_code.txt");

        // ====== Step 1: Load MNT ======
        class MNTEntry {
            String name;
            int pp, kp, mdtp, kpdtp;
        }

        Map<String, MNTEntry> mntTable = new LinkedHashMap<>();
        String line;
        while ((line = mnt.readLine()) != null) {
            if (line.trim().equals("")) continue;
            String[] parts = line.trim().split("\\s+");
            if (parts.length < 5) continue;

            MNTEntry e = new MNTEntry();
            e.name = parts[0];
            e.pp = Integer.parseInt(parts[1]);
            e.kp = Integer.parseInt(parts[2]);
            e.mdtp = Integer.parseInt(parts[3]);
            e.kpdtp = Integer.parseInt(parts[4]);
            mntTable.put(e.name, e);
        }

        // ====== Step 2: Load MDT ======
        List<String> mdtLines = new ArrayList<>();
        while ((line = mdt.readLine()) != null) {
            mdtLines.add(line.trim());
        }

        // ====== Step 3: Load KPDTAB ======
        List<String[]> kpdtList = new ArrayList<>();
        while ((line = kpdt.readLine()) != null) {
            if (line.trim().equals("")) continue;
            String[] parts = line.trim().split("\\s+");
            kpdtList.add(parts);
        }

        // ====== Step 4: Process Intermediate Code ======
        while ((line = ir.readLine()) != null) {
            if (line.trim().equals("")) continue;
            String[] parts = line.trim().split("\\s+");

            // Not a macro call
            if (!mntTable.containsKey(parts[0])) {
                output.write(line + "\n");
                continue;
            }

            // ====== Macro Expansion ======
            String macroName = parts[0];
            MNTEntry mntEntry = mntTable.get(macroName);

            // Read PNTAB for that macro
            Map<Integer, String> pntabMap = new LinkedHashMap<>();
            pnt.close();
            pnt = new BufferedReader(new FileReader("pntab.txt"));
            while ((line = pnt.readLine()) != null) {
                if (line.startsWith(macroName + ":")) {
                    String[] p = line.split("\\s+");
                    for (int i = 1; i < p.length; i++) {
                        pntabMap.put(i, p[i]);
                    }
                    break;
                }
            }

            // Step 5: Handle Arguments
            String[] argPart = line.trim().split("\\s+");
            if (argPart.length > 1) {
                args = argPart[1].split(",");
            }

            // Initialize APTAB with keyword defaults
            Map<String, String> aptab = new LinkedHashMap<>();
            for (int i = 0; i < mntEntry.kp; i++) {
                String[] kv = kpdtList.get(mntEntry.kpdtp - 1 + i);
                String key = kv[0];
                String val = kv.length > 1 ? kv[1] : "-";
                aptab.put(key, val);
            }

            // Fill positional params
            int pos = 1;
            for (int i = 0; i < mntEntry.pp && i < args.length; i++) {
                String arg = args[i].trim();
                if (arg.contains("=")) break;
                String key = pntabMap.get(pos);
                aptab.put(key, arg);
                pos++;
            }

            // Fill keyword params (override defaults)
            for (int i = 0; i < args.length; i++) {
                String arg = args[i].trim();
                if (arg.contains("=")) {
                    String[] kv = arg.split("=");
                    String key = kv[0].replace("&", "");
                    String val = (kv.length > 1) ? kv[1] : "-";
                    aptab.put(key, val);
                }
            }

            // ====== Expand MDT ======
            int i = mntEntry.mdtp - 1;
            while (i < mdtLines.size()) {
                String mdtLine = mdtLines.get(i);
                if (mdtLine.equalsIgnoreCase("MEND")) break;

                // Replace (P,n) with actual value
                for (Map.Entry<String, String> entry : aptab.entrySet()) {
                    String param = entry.getKey();
                    String val = entry.getValue();
                    for (int keyNo = 1; keyNo <= pntabMap.size(); keyNo++) {
                        if (pntabMap.get(keyNo).equals(param)) {
                            mdtLine = mdtLine.replace("(P," + keyNo + ")", val);
                        }
                    }
                }
                output.write(mdtLine + "\n");
                i++;
            }
        }

        // ====== Close All Files ======
        mnt.close();
        mdt.close();
        kpdt.close();
        pnt.close();
        ir.close();
        output.close();

        System.out.println("Macro Pass2 Processing done. :)");
    }
}
