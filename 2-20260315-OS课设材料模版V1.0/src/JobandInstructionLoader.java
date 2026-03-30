import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 作业和指令加载器
 * 从文件中读取作业信息和指令信息
 */
public class JobandInstructionLoader {

    /**
     * 从文件中读取指令
     * @param filePath 指令文件路径
     * @return 指令列表
     */
    public static List<Instruction> loadInstructions(String filePath) throws IOException {
        List<Instruction> instructions = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length == 2) {
                    int id = Integer.parseInt(parts[0].trim());
                    int state = Integer.parseInt(parts[1].trim());
                    Instruction instruction = new Instruction(id, state);
                    instructions.add(instruction);
                }
            }
        }
        return instructions;
    }

    /**
     * 从作业请求文件中读取作业信息
     * 格式: 作业编号,请求时间,优先级
     * @param filePath 作业请求文件路径
     * @return 作业信息列表
     */
    public static List<Job> loadJobs(String filePath) throws IOException {
        List<Job> jobs = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                if (parts.length == 3) {
                    int jobId = Integer.parseInt(parts[0].trim());
                    int inTime = Integer.parseInt(parts[1].trim());
                    int priority = Integer.parseInt(parts[2].trim());
                    // instructionCount先设为0，加载指令后更新
                    Job job = new Job(jobId, inTime, 0);
                    job.setPriority(priority);
                    jobs.add(job);
                }
            }
        }
        return jobs;
    }

    /**
     * 封装的加载作业和指令的方法
     * @param jobsFilePath           作业文件路径
     * @param instructionsFolderPath 指令文件夹路径
     * @return jobs 包含所有作业的列表
     */
    public static List<Job> loadAllJobsAndInstructions(String jobsFilePath, String instructionsFolderPath) throws IOException {
        List<Job> jobs = loadJobs(jobsFilePath);

        // 过滤掉没有对应指令文件的作业
        List<Job> validJobs = new ArrayList<>();
        for (Job job : jobs) {
            String instructionFilePath = instructionsFolderPath + job.getJobId() + ".txt";
            java.io.File file = new java.io.File(instructionFilePath);
            if (!file.exists()) {
                System.out.println("警告: 作业" + job.getJobId() + "的指令文件不存在，跳过: " + instructionFilePath);
                continue;
            }

            List<Instruction> instructions = loadInstructions(instructionFilePath);
            job.setInstructions(instructions);
            // setInstructions已经更新了instructionCount

            System.out.println("作业 " + job.getJobId() + " 加载成功，到达时间: " + job.getInTime()
                    + "，指令数量: " + job.getInstructionCount()
                    + "，计算指令: " + job.getComputeInstructionCount()
                    + "，所需内存: " + job.getMemoryRequired() + "B");
            validJobs.add(job);
        }
        return validJobs;
    }
}
