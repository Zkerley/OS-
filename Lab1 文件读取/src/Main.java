import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String jobsFilePath = "input/jobs-input.txt";
        String instructionsFolderPath = "input/";
        String outputFolderPath = "output";
        String outputFilePath = outputFolderPath + "/jobs-output.txt";

        // 用于在最后恢复系统原本的输出流
        PrintStream originalConsoleOut = System.out;

        try {
            // 1. 检测并自动创建 output 文件夹
            Path outDir = Paths.get(outputFolderPath);
            if (!Files.exists(outDir)) {
                Files.createDirectories(outDir);
                originalConsoleOut.println("检测到 output 文件夹不存在，已自动创建。");
            } else {
                originalConsoleOut.println("检测到 output 文件夹已存在。");
            }

            // 在“字符串”层面实现双向分流！
            // 给文件专门配一个纯正的 UTF-8 打印流
            @SuppressWarnings("resource")
            PrintStream fileOut = new PrintStream(new FileOutputStream(outputFilePath), true, "UTF-8");

            // 创建一个虚假的打印流来拦截字符串
            PrintStream dualStream = new PrintStream(new OutputStream() {
                @Override
                public void write(int b) {
                    /* 占位符，不直接处理字节 */ }
            }) {
                // 拦截所有的 String 打印动作，分别交给两个流自己去处理编码！
                @Override
                public void println(String x) {
                    originalConsoleOut.println(x); // 控制台自己处理（底层自动适应黑窗口的 GBK）
                    fileOut.println(x); // 文件流自己处理（严格保证文件的 UTF-8）
                }

                @Override
                public void print(String x) {
                    originalConsoleOut.print(x);
                    fileOut.print(x);
                }

                @Override
                public void println(Object x) {
                    String s = String.valueOf(x);
                    originalConsoleOut.println(s);
                    fileOut.println(s);
                }

                @Override
                public void flush() {
                    originalConsoleOut.flush();
                    fileOut.flush();
                }

                @Override
                public void close() {
                    fileOut.close(); // 只关文件流，别关控制台流
                }
            };

            // 替换系统的标准输出流
            System.setOut(dualStream);

            // 执行核心逻辑
            System.out.println("====== 实验一：文件读取详细日志 ======");

            List<Job> jobs = JobandInstructionLoader.loadAllJobsAndInstructions(jobsFilePath, instructionsFolderPath);

            System.out.println("\n====== 所有作业加载完成汇总 ======");
            for (Job job : jobs) {
                System.out.println("作业ID: " + job.getJobId() +
                        ", 到达时间: " + job.getInTime() +
                        ", 指令数量: " + job.getInstructionCount());
            }

            // 4. 恢复原始输出流并关闭文件
            System.setOut(originalConsoleOut);
            dualStream.close();

            System.out.println("\n成功将实验过程保存至: " + outputFilePath);

        } catch (Exception e) {
            System.setOut(originalConsoleOut);
            System.err.println("程序运行发生错误: " + e.getMessage());
            e.printStackTrace();
        }

        // 5. 防闪退机制
        System.out.println("\n=========================================");
        System.out.println("程序运行完毕！请按回车键 (Enter) 退出窗口...");
        Scanner scanner = new Scanner(System.in);
        scanner.nextLine();
        scanner.close();
    }
}