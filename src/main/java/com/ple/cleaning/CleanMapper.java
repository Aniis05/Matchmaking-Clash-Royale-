package com.ple.cleaning;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.ple.model.GameRecord;
import com.ple.model.Player;

public class CleanMapper extends Mapper<LongWritable, Text, Text, Text> {

    private static final Gson GSON = new Gson();
    private static final DateTimeFormatter ISO_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    public enum Validation {
        TOTAL_LINES,
        VALID,
        INVALID_JSON,
        INVALID_PLAYERS,
        INVALID_DECK,
        INVALID_DATE,
        INVALID_UTAG,
        OTHER,
        EXACT_DUPLICATE,
        SAME_GAME_DUPLICATE
    }

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        context.getCounter(Validation.TOTAL_LINES).increment(1);

        String line = value.toString().trim();
        if (line.isEmpty()) {
            context.getCounter(Validation.OTHER).increment(1);
            return;
        }

        GameRecord game;
        try {
            game = GSON.fromJson(line, GameRecord.class);
        } catch (JsonSyntaxException e) {
            context.getCounter(Validation.INVALID_JSON).increment(1);
            return;
        }

        if (game == null || game.getPlayers() == null || game.getPlayers().size() != 2) {
            context.getCounter(Validation.INVALID_PLAYERS).increment(1);
            return;
        }

        List<Player> players = game.getPlayers();
        Player p1 = players.get(0);
        Player p2 = players.get(1);

        if (!isValidDeck(p1.getDeck()) || !isValidDeck(p2.getDeck())) {
            context.getCounter(Validation.INVALID_DECK).increment(1);
            return;
        }

        String utag1 = p1.getUtag();
        String utag2 = p2.getUtag();
        if (utag1 == null || utag2 == null) {
            context.getCounter(Validation.INVALID_UTAG).increment(1);
            return;
        }
        if (utag1.compareTo(utag2) > 0) {
            String tmp = utag1;
            utag1 = utag2;
            utag2 = tmp;
        }

        long t;
        try {
            Instant instant = Instant.from(ISO_FORMAT.parse(game.getDate()));
            t = instant.getEpochSecond();
        } catch (DateTimeParseException e) {
            context.getCounter(Validation.INVALID_DATE).increment(1);
            return;
        }

        long round = game.getRound();

        String gameKey = utag1 + "|" + utag2 + "|" + round;

        String outputValue = t + "|" + line;

        context.write(new Text(gameKey), new Text(outputValue));
        context.getCounter(Validation.VALID).increment(1);
    }

    private static long errorCount = 0;
    private static final long MAX_ERRORS_TO_LOG = 5;

    private void logError(Context context, String errorType, String line) {
        if (errorCount < MAX_ERRORS_TO_LOG) {
            try {
                context.write(new Text("__ERROR__ [" + errorType + "]"), new Text(line));
                errorCount++;
            } catch (Exception ignored) {}
        }
    }

    public static String buildDedupKey(String line) {
        if (line == null || line.trim().isEmpty()) return null;

        GameRecord game;
        try {
            game = GSON.fromJson(line, GameRecord.class);
        } catch (JsonSyntaxException e) {
            return null;
        }

        if (game == null || game.getPlayers() == null || game.getPlayers().size() != 2) {
            return null;
        }

        List<Player> players = game.getPlayers();
        Player p1 = players.get(0);
        Player p2 = players.get(1);

        if (!isValidDeck(p1.getDeck()) || !isValidDeck(p2.getDeck())) {
            return null;
        }

        String utag1 = p1.getUtag();
        String utag2 = p2.getUtag();
        if (utag1 == null || utag2 == null) {
            return null;
        }

        if (utag1.compareTo(utag2) > 0) {
            String tmp = utag1;
            utag1 = utag2;
            utag2 = tmp;
        }

        long round = game.getRound();
        return utag1 + "|" + utag2 + "|" + round;
    }

    public static boolean isValidDeck(String deck) {
        if (deck == null || deck.length() != 16) return false;
        for (int i = 0; i < 16; i++) {
            char c = deck.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F'))) {
                return false;
            }
        }
        return true;
    }
}
