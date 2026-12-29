package com.willay.spacewartuner;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** One long-lived `su` process, so root is requested once and not on every command. */
final class RootShell {
    static final class Result {
        final int code; final String out, err;
        Result(int code, String out, String err) { this.code = code; this.out = out; this.err = err; }
    }

    private final String errFile;
    private Process process;
    private Writer in;
    private BufferedReader out;

    RootShell(File cacheDir) { errFile = quote(new File(cacheDir, "stderr").getAbsolutePath()); }

    static String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    synchronized Result exec(String command) {
        try {
            if (process == null) {
                process = new ProcessBuilder("su").start();
                in = new OutputStreamWriter(process.getOutputStream(), StandardCharsets.UTF_8);
                out = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
            }
            String mark = "__" + UUID.randomUUID() + "__";
            // eval in a subshell: a syntax error or `exit` cannot kill the shared shell
            in.write("(eval " + quote(command) + ") </dev/null 2>" + errFile + "\n"
                    + "printf '\\n" + mark + " %s\\n' $?\n"
                    + "cat " + errFile + "\n"
                    + "printf '\\n" + mark + "\\n'\n");
            in.flush();
            StringBuilder stdout = new StringBuilder(), stderr = new StringBuilder();
            int code = Integer.parseInt(readTo(mark, stdout).trim());
            readTo(mark, stderr);
            return new Result(code, stdout.toString(), stderr.toString());
        } catch (Exception e) {
            close();
            return new Result(1, "", "Root access unavailable: " + e.getMessage());
        }
    }

    /** Collects lines until the marker line and returns what follows the marker. */
    private String readTo(String mark, StringBuilder into) throws IOException {
        String line;
        while ((line = out.readLine()) != null) {
            if (line.startsWith(mark)) {
                // drop the newline the printf added before the marker
                if (into.length() > 0) into.setLength(into.length() - 1);
                return line.substring(mark.length());
            }
            into.append(line).append('\n');
        }
        throw new EOFException("su exited (grant root to this app)");
    }

    synchronized void close() {
        if (process != null) process.destroy();
        process = null;
    }
}
