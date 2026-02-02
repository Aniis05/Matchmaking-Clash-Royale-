package com.ple.edges;

import java.net.URI;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class EdgeJob {
    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("Usage: GraphEdgeJob <input> <whitelist> <output>");
            System.exit(1);
        }

        String inputPath = args[0];
        String whitelistPath = args[1];
        String outputPath = args[2];

        Configuration conf = new Configuration();
        conf.set("whitelist.filename", "whitelist.txt");

        Job job = Job.getInstance(conf, "Graph Edge Construction");
        job.setJarByClass(EdgeJob.class);

        job.setMapperClass(EdgeMapper.class);
        job.setReducerClass(EdgeReducer.class);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(Text.class);

        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);

        // Add whitelist to distributed cache
        job.addCacheFile(new URI(whitelistPath + "#" + "whitelist.txt"));

        TextInputFormat.addInputPath(job, new Path(inputPath));
        TextOutputFormat.setOutputPath(job, new Path(outputPath));

        System.exit(job.waitForCompletion(true) ? 0 : 1);
    }
}
