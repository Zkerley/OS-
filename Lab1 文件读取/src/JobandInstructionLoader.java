import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class JobandInstructionLoader {

    /**
     * 从文件中读取指令
     *
     * @param filePath 指令文件路径
     * @return 指令列表
     * @throws IOException 读取文件时发生的异常
     */
    public static List<Instruction> loadInstructions(String filePath) throws IOException {
        List<Instruction> instructions = new ArrayList<>();

        // 1. 使用 BufferedReader 来读取文件 (严格采用指导手册的方式 1)
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            // 每读取一行后，只要不为空，就进行处理
            while ((line = reader.readLine()) != null) {
                line = line.trim(); // 去除首尾多余空格
                if (line.isEmpty()) continue; // 跳过空行

                // 2. 按照逗号分隔获取指令的 ID 和状态
                String[] parts = line.split(",");
                if (parts.length == 2) {
                    int instructionId = Integer.parseInt(parts[0].trim());
                    int state = Integer.parseInt(parts[1].trim());

                    // 3. 使用这些信息创建一个新的 Instruction 对象，并将其添加到指令列表中。
                    // 注意：Instruction的构造函数里已经自带了 System.out.println 打印成功信息
                    Instruction instruction = new Instruction(instructionId, state);
                    instructions.add(instruction);
                }
            }
        }
        // 4. 最后返回指令列表
        return instructions;
    }

    /**
     * 从作业请求文件中读取作业信息
     *
     * @param filePath 作业请求文件路径
     * @return 作业信息列表
     * @throws IOException 读取文件时发生的异常
     */
    public static List<Job> loadJobs(String filePath) throws IOException {
        List<Job> jobs = new ArrayList<>();

        // 1. 使用 BufferedReader 来读取文件 (严格采用指导手册的方式 1)
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                // 2. 按照逗号分隔获取作业的 ID、到达时间和指令数量
                String[] parts = line.split(",");
                if (parts.length == 3) {
                    int jobId = Integer.parseInt(parts[0].trim());
                    int inTime = Integer.parseInt(parts[1].trim());
                    int instructionCount = Integer.parseInt(parts[2].trim());

                    // 3. 使用这些信息创建一个新的 Job 对象，并将其添加到作业列表中。
                    // 注意：Job的构造函数里已经自带了 System.out.println 打印成功信息
                    Job job = new Job(jobId, inTime, instructionCount);
                    jobs.add(job);
                }
            }
        }
        // 4. 最后返回作业列表
        return jobs;
    }

    /**
     * 封装的加载作业和指令的方法
     *
     * @param jobsFilePath           作业文件路径
     * @param instructionsFolderPath 指令文件夹路径
     * @return 包含所有作业的列表
     * @throws IOException 读取文件时发生的异常
     */
    public static List<Job> loadAllJobsAndInstructions(String jobsFilePath, String instructionsFolderPath) throws IOException {

        // 1. 首先调用 loadJobs() 方法读取作业信息。
        List<Job> jobs = loadJobs(jobsFilePath);

        // 2. 对于每个作业，使用其 jobId 来构建指令文件的路径。
        for (Job job : jobs) {
            // 拼接出完整的指令文件路径，例如 "input/" + "1" + ".txt" 变成 "input/1.txt"
            String instructionFilePath = instructionsFolderPath + job.getJobId() + ".txt";

            // 3. 调用 loadInstructions() 方法读取每个作业的指令。
            List<Instruction> instructions = loadInstructions(instructionFilePath);

            // 4. 将每个作业的指令列表设置到相应的作业对象中。
            job.setInstructions(instructions);
        }

        // 5. 打印每个作业和指令的加载信息已经在各自的构造方法和 Main 函数中完成。

        // 返回加载的所有作业列表
        return jobs;
    }
}