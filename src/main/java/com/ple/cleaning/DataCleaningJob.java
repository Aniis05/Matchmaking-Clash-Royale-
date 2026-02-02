package com.ple.cleaning;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class DataCleaningJob {

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("Usage: DataCleaningJob <input> <output> <clean|duplicates>");
            System.exit(1);
        }

        Configuration conf = new Configuration();
        conf.set("dedup.mode", args[2]); // 👈 mode injecté ici

        Job job = Job.getInstance(conf, "ClashRoyale-DataCleaning");

        job.setJarByClass(DataCleaningJob.class);
        job.setMapperClass(CleanMapper.class);
        job.setReducerClass(UnifiedDedupReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(Text.class);

        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(NullWritable.class);

        TextInputFormat.addInputPath(job, new Path(args[0]));
        TextOutputFormat.setOutputPath(job, new Path(args[1]));

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}
