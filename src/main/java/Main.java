import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        String currentDir = System.getProperty("user.dir");

        while (true) {
            System.out.print("$ ");

            String input = sc.nextLine();

            if (input == null || input.isBlank()) {
                continue;
            }

            List<String> rawTokens = parseInput(input);

            if (rawTokens.isEmpty()) {
                continue;
            }

            Redirection redirection = extractRedirections(rawTokens);
            List<String> tokens = redirection.commandArgs;

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);

            if (command.equals("exit")) {
                break;
            }

            if (!isBuiltin(command)) {
                File executable = findExecutable(command);

                if (executable != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(tokens);
                        pb.directory(new File(currentDir));
                        pb.inheritIO();

                        if (redirection.stdoutFile != null) {
                            pb.redirectOutput(redirection.stdoutAppend
                                    ? ProcessBuilder.Redirect.appendTo(new File(redirection.stdoutFile))
                                    : ProcessBuilder.Redirect.to(new File(redirection.stdoutFile)));
                        }

                        if (redirection.stderrFile != null) {
                            pb.redirectError(redirection.stderrAppend
                                    ? ProcessBuilder.Redirect.appendTo(new File(redirection.stderrFile))
                                    : ProcessBuilder.Redirect.to(new File(redirection.stderrFile)));
                        }

                        Process process = pb.start();
                        process.waitFor();

                    } catch (Exception e) {
                        e.printStackTrace();
                    }

                    continue;
                }
            }

            PrintStream out = System.out;
            PrintStream err = System.err;
            boolean redirectedOut = false;
            boolean redirectedErr = false;

            try {
                if (redirection.stdoutFile != null) {
                    out = new PrintStream(new FileOutputStream(redirection.stdoutFile, redirection.stdoutAppend));
                    redirectedOut = true;
                }

                if (redirection.stderrFile != null) {
                    err = new PrintStream(new FileOutputStream(redirection.stderrFile, redirection.stderrAppend));
                    redirectedErr = true;
                }
            } catch (IOException e) {
                System.err.println(command + ": " + e.getMessage());
                continue;
            }

            try {
                if (command.equals("echo")) {
                    for (int i = 1; i < tokens.size(); i++) {
                        if (i > 1) {
                            out.print(" ");
                        }
                        out.print(tokens.get(i));
                    }
                    out.println();
                }

                else if (command.equals("type")) {
                    if (tokens.size() < 2) {
                        continue;
                    }

                    String target = tokens.get(1);

                    if (isBuiltin(target)) {
                        out.println(target + " is a shell builtin");
                    } else {
                        File executable = findExecutable(target);

                        if (executable != null) {
                            out.println(
                                    target + " is " + executable.getAbsolutePath());
                        } else {
                            out.println(target + ": not found");
                        }
                    }
                }

                else if (command.equals("pwd")) {
                    out.println(currentDir);
                }

                else if (command.equals("cd")) {
                    if (tokens.size() < 2) {
                        continue;
                    }

                    String targetDir = tokens.get(1);

                    if (targetDir.equals("~")) {
                        targetDir = System.getenv("HOME");
                    }

                    File dir;

                    if (targetDir.startsWith("/")) {
                        dir = new File(targetDir);
                    } else {
                        dir = new File(currentDir, targetDir);
                    }

                    try {
                        String resolvedPath = dir.getCanonicalPath();
                        File resolvedDir = new File(resolvedPath);

                        if (resolvedDir.exists() && resolvedDir.isDirectory()) {
                            currentDir = resolvedPath;
                        } else {
                            err.println(
                                    "cd: " + targetDir + ": No such file or directory");
                        }

                    } catch (IOException e) {
                        err.println(
                                "cd: " + targetDir + ": No such file or directory");
                    }
                }

                else {
                    err.println(command + ": command not found");
                }
            } finally {
                if (redirectedOut) {
                    out.close();
                }
                if (redirectedErr) {
                    err.close();
                }
            }
        }

        sc.close();
    }

    private static boolean isBuiltin(String cmd) {
        return cmd.equals("echo")
                || cmd.equals("exit")
                || cmd.equals("type")
                || cmd.equals("pwd")
                || cmd.equals("cd");
    }

    private static File findExecutable(String command) {
        String pathEnv = System.getenv("PATH");

        if (pathEnv == null) {
            return null;
        }

        String[] paths = pathEnv.split(File.pathSeparator);

        for (String path : paths) {
            File file = new File(path, command);

            if (file.exists() && file.canExecute()) {
                return file;
            }
        }

        return null;
    }

    private static boolean isDoubleQuoteEscapable(char c) {
        return c == '"' || c == '\\' || c == '$' || c == '`';
    }

    private static List<String> parseInput(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inToken = false;
        char quoteChar = 0;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (quoteChar != 0) {
                if (c == quoteChar) {
                    quoteChar = 0;
                } else if (quoteChar == '"' && c == '\\' && i + 1 < input.length()
                        && isDoubleQuoteEscapable(input.charAt(i + 1))) {
                    current.append(input.charAt(i + 1));
                    i++;
                } else {
                    current.append(c);
                }
                continue;
            }

            if (c == '\\') {
                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                } else {
                    current.append(c);
                }
                inToken = true;
                continue;
            }

            if (c == '\'' || c == '"') {
                quoteChar = c;
                inToken = true;
                continue;
            }

            if (Character.isWhitespace(c)) {
                if (inToken) {
                    args.add(current.toString());
                    current.setLength(0);
                    inToken = false;
                }
                continue;
            }

            current.append(c);
            inToken = true;
        }

        if (inToken) {
            args.add(current.toString());
        }

        return args;
    }

    private static class Redirection {
        List<String> commandArgs;
        String stdoutFile;
        boolean stdoutAppend;
        String stderrFile;
        boolean stderrAppend;
    }

    private static Redirection extractRedirections(List<String> tokens) {
        Redirection redirection = new Redirection();
        List<String> commandArgs = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);

            if ((token.equals(">") || token.equals("1>")) && i + 1 < tokens.size()) {
                redirection.stdoutFile = tokens.get(i + 1);
                redirection.stdoutAppend = false;
                i++;
            }

            else if (token.equals("2>") && i + 1 < tokens.size()) {
                redirection.stderrFile = tokens.get(i + 1);
                redirection.stderrAppend = false;
                i++;
            }

            else if ((token.equals(">>") || token.equals("1>>")) && i + 1 < tokens.size()) {
                redirection.stdoutFile = tokens.get(i + 1);
                redirection.stdoutAppend = true;
                i++;
            }

            else if (token.equals("2>>") && i + 1 < tokens.size()) {
                redirection.stderrFile = tokens.get(i + 1);
                redirection.stderrAppend = true;
                i++;
            }

            else {
                commandArgs.add(token);
            }
        }

        redirection.commandArgs = commandArgs;
        return redirection;
    }
}