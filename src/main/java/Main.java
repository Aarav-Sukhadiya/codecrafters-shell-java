import java.io.File;
import java.io.IOException;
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

            List<String> tokens = parseInput(input);

            if (tokens.isEmpty()) {
                continue;
            }

            String command = tokens.get(0);

            if (command.equals("exit")) {
                break;
            }

            else if (command.equals("echo")) {
                for (int i = 1; i < tokens.size(); i++) {
                    if (i > 1) {
                        System.out.print(" ");
                    }
                    System.out.print(tokens.get(i));
                }
                System.out.println();
            }

            else if (command.equals("type")) {
                if (tokens.size() < 2) {
                    continue;
                }

                String target = tokens.get(1);

                if (isBuiltin(target)) {
                    System.out.println(target + " is a shell builtin");
                } else {
                    File executable = findExecutable(target);

                    if (executable != null) {
                        System.out.println(
                                target + " is " + executable.getAbsolutePath());
                    } else {
                        System.out.println(target + ": not found");
                    }
                }
            }

            else if (command.equals("pwd")) {
                System.out.println(currentDir);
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
                        System.out.println(
                                "cd: " + targetDir + ": No such file or directory");
                    }

                } catch (IOException e) {
                    System.out.println(
                            "cd: " + targetDir + ": No such file or directory");
                }
            }

            else {
                File executable = findExecutable(command);

                if (executable != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(tokens);
                        pb.directory(new File(currentDir));
                        pb.inheritIO();

                        Process process = pb.start();
                        process.waitFor();

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                } else {
                    System.out.println(command + ": command not found");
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
}