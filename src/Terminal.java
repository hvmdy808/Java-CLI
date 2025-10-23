import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Scanner;

public class Terminal {
  static File currentDirectory = new File(System.getProperty("user.dir"));

  public static String pwd() {
    return currentDirectory.getAbsolutePath();
  }

  public static void cd(String[] args) {

    if (args.length == 0) {
      currentDirectory = new File(System.getProperty("user.home"));
      return;
    }
    String fullPath = String.join(" ", args).replace("\"", "").trim();

    if (fullPath.equals("..")) {
      File parent = currentDirectory.getParentFile();
      if (parent != null) {
        currentDirectory = parent;
      } else {
        System.out.println("Already at root directory.");
      }
      return;
    }
    File newDir = new File(fullPath);
    if (!newDir.isAbsolute()) {
      newDir = new File(currentDirectory, fullPath);
    }
    if (newDir.exists() && newDir.isDirectory()) {
      currentDirectory = newDir;
    } else {
      System.out.println("Error: Directory not found.");
    }
  }

  public static void touch(String[] args) {
    if (args.length != 1) {
      System.out.println("Command 'touch' takes exactly one argument.");
      return;
    }

    String filePath = args[0];
    File file;

    // Handle absolute or relative paths
    if (new File(filePath).isAbsolute()) {
      file = new File(filePath);
    } else {
      file = new File(currentDirectory, filePath);
    }

    try {
      // Create parent directories if they don't exist
      File parentDir = file.getParentFile();
      if (parentDir != null && !parentDir.exists()) {
        parentDir.mkdirs();
      }

      // Create the file
      if (file.exists()) {
        // Update timestamp if file exists (standard touch behavior)
        file.setLastModified(System.currentTimeMillis());
        System.out.println("File timestamp updated: " + file.getName());
      } else if (file.createNewFile()) {
        System.out.println("File created: " + file.getName());
      } else {
        System.out.println("Error: Could not create the file.");
      }
    } catch (Exception e) {
      System.out.println("Error: " + e.getMessage());
    }
  }

  public static String cat(String[] args) {
    if (args.length < 1 || args.length > 2) {
      throw new IllegalArgumentException("Command 'cat' takes one or two arguments.");
    }

    StringBuilder content = new StringBuilder();

    // Process each file
    for (String filePath : args) {
      File file;

      // Handle absolute or relative paths
      if (new File(filePath).isAbsolute()) {
        file = new File(filePath);
      } else {
        file = new File(currentDirectory, filePath);
      }

      // Check if file exists
      if (!file.exists() || !file.isFile()) {
        throw new IllegalArgumentException("File not found: " + filePath);
      }

      try {
        // Read file content
        Scanner scanner = new Scanner(file);
        while (scanner.hasNextLine()) {
          content.append(scanner.nextLine()).append("\n");

        }
        scanner.close();
      } catch (Exception e) {
        throw new IllegalArgumentException("Error reading file: " + filePath);
      }
    }
    return content.toString();
  }

  public static String ls() {
    File[] files = currentDirectory.listFiles();
    StringBuilder result = new StringBuilder();

    if (files == null || files.length == 0) {
      return null;
    }
    Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
    String[] fileNames = new String[files.length];
    for (int i = 0; i < files.length; i++) {
      fileNames[i] = files[i].getName();
    }
    for (String name : fileNames) {
      result.append(name).append("\n");
    }
    return result.toString();

  }

  public static void main(String[] args) {
    Scanner scanner = new Scanner(System.in);
    while (true) {
      Parser parser = new Parser();
      System.out.print("> ");
      String input = scanner.nextLine();
      input = input.trim();
      try {
        if (!parser.parse(input))
          continue;
        String result = switch (parser.getCommandName()) {
          case "pwd" -> pwd();
          case "cd" -> {
            cd(parser.getArgs());
            yield "";
          }
          case "ls" -> ls();
          case "touch" -> {
            touch(parser.getArgs());
            yield "";
          }
          case "cat" -> cat(parser.getArgs());
          case "wc" -> wc(parser.getArgs()[0]);
          case "exit" -> {
            System.out.println("Exiting terminal.");
            scanner.close();
            System.exit(0);
            yield "";
          }
          default -> throw new IllegalArgumentException("Unknown command: " + parser.getCommandName());
        };

        if (parser.hasRedirection()) {
          System.out.println("Redirecting output to: " + parser.getRedirectFile());
          if (parser.isAppend()) {
            appendOutput(result, parser.getRedirectFile());
          } else {
            redirectOutput(result, parser.getRedirectFile());
          }
        } else {
          System.out.println(result);
        }

      } catch (Exception e) {
        System.out.println("Error: " + e.getMessage());
      }

    }
  }

  public static String wc(String filePath) {
    int wordsNumber = 0, charNumber = 0, linesNumber = 0;
    File file;
    if (new File(filePath).isAbsolute()) {
      file = new File(filePath);
    } else {
      file = new File(currentDirectory, filePath);
    }
    try {
      Scanner scanner = new Scanner(file);
      StringBuilder result = new StringBuilder();

      while (scanner.hasNextLine()) {
        linesNumber++;
        String line = scanner.nextLine();
        charNumber += line.length();
        wordsNumber += line.trim().split("\\s+").length;
      }
      scanner.close();

      result.append(linesNumber).append(" ")
          .append(wordsNumber).append(" ")
          .append(charNumber).append(" ")
          .append(filePath).append("\n");

      return result.toString();

    } catch (FileNotFoundException e) {
      throw new IllegalArgumentException("File not found: " + filePath);
    }

  }

  public static void redirectOutput(String output, String filePath) {
    try {
      FileWriter writer = new FileWriter(filePath);
      writer.write(output);
      writer.close();
    } catch (IOException e) {
      throw new IllegalArgumentException("Error: File writing to file " + filePath);
    }
  }

  public static void appendOutput(String output, String filePath) {
    try {
      FileWriter writer = new FileWriter(filePath, true);
      writer.write(output);
      writer.close();
    } catch (IOException e) {
      throw new IllegalArgumentException("Error: File appending to file " + filePath);
    }
  }
}
