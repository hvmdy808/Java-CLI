import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

class Parser {
  String commandName;
  String[] args;
  boolean isAppend = false;
  String redirectFile = null;

  private final Map<String, Integer> COMMANDS_LEAST_ARGS = new HashMap<>() {
    {
      put("pwd", 0);
      put("cd", 0);
      put("ls", 0);
      put("mkdir", 1);
      put("rmdir", 1);
      put("touch", 1);
      put("cp", 2);
      put("cp -r", 2);
      put("rm", 1);
      put("cat", 1);
      put("wc", 1);
      put("zip", 1);
      put("zip -r", 2);
      put("unzip", 1);
      put("exit", 0);
    }
  };

  public boolean parse(String input) {
    if (input == null || input.isEmpty()) {
      return false;
    }

    String[] splited = input.split("\\s+");
    this.commandName = splited[0];
    String[] args = Arrays.copyOfRange(splited, 1, splited.length);

    if (!COMMANDS_LEAST_ARGS.containsKey(this.commandName)) {
      throw new IllegalArgumentException("Unknown command: " + this.commandName);
    }

    if (this.commandName.equals("cp") && args.length > 2 && args[0].equals("-r")) {
      this.commandName = "cp -r";
      args = Arrays.copyOfRange(args, 1, args.length);
    }

    if (this.commandName.equals("zip") && args.length > 2 && args[0].equals("-r")) {
      this.commandName = "zip -r";
      args = Arrays.copyOfRange(args, 1, args.length);
    }


    if (args.length >= 2 && (args[args.length - 2].equals(">") || args[args.length - 2].equals(">>"))) {
      this.redirectFile = args[args.length - 1];
      switch (args[args.length - 2]) {
        case ">" -> this.isAppend = false;
        case ">>" -> this.isAppend = true;
      }
      args = Arrays.copyOfRange(args, 0, args.length - 2);
    }

    if (COMMANDS_LEAST_ARGS.get(this.commandName) > args.length ) {
      throw new IllegalArgumentException("Not enough arguments for command: " + this.commandName);
    }
    this.args = args;
    return true;
  }

  public String getCommandName() {
    return commandName;
  }

  public String[] getArgs() {
    return args;
  }

  public boolean isAppend() {
    return isAppend;
  }

  public String getRedirectFile() {
    return redirectFile;
  }

  public boolean hasRedirection() {
    return redirectFile != null;
  }
}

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

  public static void mkdir(String[] args) {
    if (args.length == 0) {
      System.out.println("Command 'mkdir' requires at least one argument.");
      return;
    }

    for (String dirPath : args) {
      File dir;
      if (new File(dirPath).isAbsolute()) {
        dir = new File(dirPath);
      } else {
        dir = new File(currentDirectory, dirPath);
      }
      if (dir.exists()) {
        System.out.println("Directory already exists: " + dir.getPath());
      } else if (dir.mkdirs()) {
        System.out.println("Directory created: " + dir.getPath());
      } else {
        System.out.println("Failed to create directory: " + dir.getPath());
      }
    }
  }

  public static void rmdir(String[] args) {
    if (args.length != 1) {
      System.out.println("Command 'rmdir' takes exactly one argument.");
      return;
    }
    String target = args[0].trim();
    if (target.equals("*")) {
      File[] files = currentDirectory.listFiles();
      if (files == null || files.length == 0) {
        System.out.println("No directories found in current directory.");
        return;
      }
      boolean deletedAny = false;
      for (File f : files) {
        if (f.isDirectory() && f.list().length == 0) {
          if (f.delete()) {
            System.out.println("Deleted empty directory: " + f.getName());
            deletedAny = true;
          } else {
            System.out.println("Failed to delete: " + f.getName());
          }
        }
      }
      if (!deletedAny) {
        System.out.println("No empty directories found to delete.");
      }
      return;
    }
    File dir;
    if (new File(target).isAbsolute()) {
      dir = new File(target);
    } else {
      dir = new File(currentDirectory, target);
    }
    if (!dir.exists()) {
      System.out.println("Error: Directory not found -> " + dir.getPath());
      return;
    }
    if (!dir.isDirectory()) {
      System.out.println("Error: Not a directory -> " + dir.getPath());
      return;
    }
    if (dir.list().length > 0) {
      System.out.println("Error: Directory not empty -> " + dir.getPath());
      return;
    }
    if (dir.delete()) {
      System.out.println("Directory deleted: " + dir.getPath());
    } else {
      System.out.println("Failed to delete directory: " + dir.getPath());
    }
  }

  public static void rm(String[] args) {
    if (args.length != 1) {
      System.out.println("Command 'rm' takes exactly one argument.");
      return;
    }
    String fileName = args[0].trim();
    File file;
    if (new File(fileName).isAbsolute()) {
      file = new File(fileName);
    } else {
      file = new File(currentDirectory, fileName);
    }
    if (!file.exists()) {
      System.out.println("Error: File not found -> " + file.getPath());
      return;
    }
    if (file.isDirectory()) {
      System.out.println("Error: '" + file.getName() + "' is a directory. Use rmdir instead.");
      return;
    }
    if (file.delete()) {
      System.out.println("File deleted: " + file.getName());
    } else {
      System.out.println("Error: Could not delete file -> " + file.getPath());
    }
  }

  public static void cp(String[] args) {
    try {
      String filePath1 = args[0];
      String filePath2 = args[1];

      Path file1;
      Path file2;

      if (new File(filePath1).isAbsolute()) {
        file1 = new File(filePath1).toPath();
      } else {
        file1 = new File(currentDirectory, filePath1).toPath();
      }
      if (new File(filePath2).isAbsolute()) {
        file2 = new File(filePath2).toPath();
      } else {
        file2 = new File(currentDirectory, filePath2).toPath();
      }

      if(Files.isDirectory(file1) || Files.isDirectory(file2)) {
        System.out.println("Only files are allowed not directories.");
        return;
      }
      if(!Files.exists(file1)) {
        System.out.println("File " + file1 + " does not exist.");
      }else{
        if(!Files.exists(file2.getParent())) {
          System.out.println("cp: cannot create file — destination directory does not exist");
        }else{
          Files.copy(file1, file2, StandardCopyOption.REPLACE_EXISTING);
        }
      }
    }catch (IOException e) {
      System.out.println("Can not copy to destination directory: " + e.getMessage());
    }
  }

  public static void cpr(String[] args) {
    try {
      Path src;
      Path dest;

      if (new File(args[0]).isAbsolute()) {
        src = new File(args[0]).toPath();
      } else {
        src = new File(currentDirectory, args[0]).toPath();
      }
      if (new File(args[1]).isAbsolute()) {
        dest = new File(args[1]).toPath();
      } else {
        dest = new File(currentDirectory, args[1]).toPath();
      }

      if(!Files.exists(dest)) {
        Files.createDirectories(dest);
      }

      if(!Files.exists(src)) {
        System.out.println("Directory " + src + " does not exist.");
        return;
      }

      if(!Files.isDirectory(src) || !Files.isDirectory(dest)) {
        System.out.println("Only directories are allowed not files.");
        return;
      }

      Files.walk(src).forEach(path ->{
        try {
          Path destination = dest.resolve(src.relativize(path));
          if(Files.isDirectory(path)){
            if(!Files.exists(destination)) {
              Files.createDirectories(destination);
            }
            return;
          }
          Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
        }catch (Exception e) {
          System.out.println("Error copying file: " + e.getMessage());
        }
      });
    }catch (IOException e) {
      System.out.println("Can not copy to destination directory: " + e.getMessage());
    }

  }

  public static void zip(String[] args) {
    Path archive;
    String filename = args[0];
    if (!filename.endsWith(".zip")) {
      filename += ".zip";
    }
    if (new File(filename).isAbsolute()) {
      archive = new File(filename).toPath();
    } else {
      archive = new File(currentDirectory, filename).toPath();
    }

    try {
      Files.createDirectories(archive.getParent());
    } catch (IOException e) {
      System.out.println("Error creating archive directory: " + e.getMessage());
      return;
    }

    if(Files.exists(archive)) {
      System.out.println("Overwriting existing file: " + archive);
    }
    if (Files.isDirectory(archive)) {
      System.out.println("You must enter a file name not directory");
      return;
    }

    ArrayList<Path> paths = new ArrayList<>();
    for (int i = 1; i < args.length; i++) {
      File file = new File(currentDirectory, args[i]);
      if (!file.exists()) {
        System.out.println("Error: " + file.getPath() + " does not exist.");
        return;
      }
      if (!file.isFile()) {
        System.out.println("Error: " + file.getPath() + " is not a file.");
        return;
      }
      Path path;
      if (new File(args[i]).isAbsolute()) {
        path = new File(args[i]).toPath();
      } else {
        path = new File(currentDirectory, args[i]).toPath();
      }
      paths.add(path);
    }

    try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(archive))) {
      for (Path file : paths) {
        ZipEntry ze = new ZipEntry(file.getFileName().toString());
        zos.putNextEntry(ze);
        Files.copy(file, zos);
        zos.closeEntry();
      }
    }catch (IOException e) {
      System.out.println("Can not create zip file: " + e.getMessage());
    }
  }

  public static void zipr(String[] args) {
    Path archive;
    String filename = args[0];
    if (!filename.endsWith(".zip")) {
      filename += ".zip";
    }
    if (new File(filename).isAbsolute()) {
      archive = new File(filename).toPath();
    } else {
      archive = new File(currentDirectory, filename).toPath();
    }

    try {
      Files.createDirectories(archive.getParent());
    } catch (IOException e) {
      System.out.println("Error creating archive directory: " + e.getMessage());
      return;
    }

    if(Files.exists(archive)) {
      System.out.println("Overwriting existing file: " + archive);
    }
    if (Files.isDirectory(archive)) {
      System.out.println("You must enter a file name not directory");
      return;
    }

    Path dir;
    if (new File(args[1]).isAbsolute()) {
      dir = new File(args[1]).toPath();
    }else {
      dir = new File(currentDirectory, args[1]).toPath();
    }

    if(!Files.exists(dir)) {
      System.out.println("Directory " + dir + " does not exist.");
      return;
    }
    if (!Files.isDirectory(dir)) {
      System.out.println("You must enter a directory name not a file");
      return;
    }

    try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(archive))){
      Files.walk(dir).forEach(path -> {
        try {
          if (Files.isDirectory(path)) return;
          ZipEntry ze = new ZipEntry(dir.relativize(path).toString());
          zos.putNextEntry(ze);
          Files.copy(path, zos);
          zos.closeEntry();
        }catch (Exception e) {
          System.out.println("Error walking file: " + e.getMessage());
        }
      });
    } catch(IOException e){
      System.out.println("Can not zip directory: " + e.getMessage());
    }

  }

  public static void unzip(String[] args) {
    Path archive;
    String filename = args[0];
    if (new File(filename).isAbsolute()) {
      archive = new File(filename).toPath();
    } else {
      archive = new File(currentDirectory, filename).toPath();
    }
    if (Files.isDirectory(archive)) {
      System.out.println("You must enter a file name not directory");
      return;
    }
    if(!Files.exists(archive)) {
      System.out.println("File " + filename + " does not exist.");
      return;
    }

    String destName;
    Path dest;
    if (args.length > 1){
      destName = args[2];
      if(!args[1].equals("-d")){
        System.out.println("Wrong argument: " + args[1]);
        return;
      }else {
        if (new File(destName).isAbsolute()) {
          dest = new File(destName).toPath();
        } else {
          dest = new File(currentDirectory, destName).toPath();
        }
      }
    }else{
      dest = currentDirectory.toPath();
    }

    try {
      Files.createDirectories(dest);
    } catch (IOException e) {
      System.out.println("Cannot create destination directory: " + e.getMessage());
      return;
    }

    try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(archive))){
      ZipEntry ze;
      while ((ze = zis.getNextEntry()) != null) {
        Path outputFile = dest.resolve(ze.getName());
        if (ze.isDirectory()) {
          Files.createDirectories(outputFile);
        } else {
          Files.createDirectories(outputFile.getParent());
          Files.copy(zis, outputFile, StandardCopyOption.REPLACE_EXISTING);
        }
        zis.closeEntry();
      }
    }catch (IOException e) {
      System.out.println("Can not unzip file: " + e.getMessage());
    }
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
          case "mkdir" -> {
            mkdir(parser.getArgs());
            yield "";
          }
          case "rmdir" -> {
            rmdir(parser.getArgs());
            yield "";
          }
          case "touch" -> {
            touch(parser.getArgs());
            yield "";
          }
          case "rm" -> {
            rm(parser.getArgs());
            yield "";
          }
          case "cat" -> cat(parser.getArgs());
          case "wc" -> wc(parser.getArgs()[0]);
          case "cp" -> {
            cp(parser.getArgs());
            yield "";
          }
          case "cp -r" -> {
            cpr(parser.getArgs());
            yield "";
          }
          case "zip" -> {
            zip(parser.getArgs());
            yield "";
          }
          case "zip -r" -> {
            zipr(parser.getArgs());
            yield "";
          }
          case "unzip" -> {
            unzip(parser.getArgs());
            yield "";
          }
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
      File file;
      if (new File(filePath).isAbsolute()) {
        file = new File(filePath);
      } else {
        file = new File(currentDirectory, filePath);
      }
      FileWriter writer = new FileWriter(file);
      writer.write(output);
      writer.close();
    } catch (IOException e) {
      throw new IllegalArgumentException("Error: File writing to file " + filePath);
    }
  }

  public static void appendOutput(String output, String filePath) {
    try {
      File file;
      if (new File(filePath).isAbsolute()) {
        file = new File(filePath);
      } else {
        file = new File(currentDirectory, filePath);
      }
      FileWriter writer = new FileWriter(file, true);
      writer.write(output);
      writer.close();
    } catch (IOException e) {
      throw new IllegalArgumentException("Error: File appending to file " + filePath);
    }
  }
}
