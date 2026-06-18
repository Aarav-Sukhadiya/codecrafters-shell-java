import java.io.File;
import java.io.IOException;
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

            if (input.equals("exit")) {
                break;
            }

            else if (input.startsWith("echo ")) {
                System.out.println(input.substring(5));
            }

            else if (input.startsWith("type ")) {
                String cmd = input.substring(5);

                if (isBuiltin(cmd)) {
                    System.out.println(cmd + " is a shell builtin");
                } else {
                    File executable = findExecutable(cmd);

                    if (executable != null) {
                        System.out.println(cmd + " is " + executable.getAbsolutePath());
                    } else {
                        System.out.println(cmd + ": not found");
                    }
                }
            }

            else if (input.equals("pwd")) {
                System.out.println(currentDir);
            }

            else if (input.startsWith("cd ")) {
                String targetDir = input.substring(3);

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
                String[] parts = input.split(" ");
                String command = parts[0];

                File executable = findExecutable(command);

                if (executable != null) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder(parts);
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
}