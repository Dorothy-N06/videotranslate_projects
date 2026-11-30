package comp3011.assignment1.service;

import java.util.ArrayList;
import java.util.List;

import comp3011.assignment1.client.WhisperVerboseResponse.WhisperWord;
import comp3011.assignment1.dto.SubtitleCue;

public final class SubtitleCueBuilder {

    private static final int MAX_LINE_LENGTH = 42;
    private static final int MAX_LINES = 2;

    public List<SubtitleCue> build(List<WhisperWord> words) {
        List<SubtitleCue> cues = new ArrayList<>();

        if (words == null || words.isEmpty()) {
            return cues;
        }
        
        StringBuilder firstLine = new StringBuilder();
        StringBuilder secondLine = new StringBuilder();
        double cueStart = words.get(0).start();
        double cueEnd = words.get(0).end();
        for (WhisperWord word : words) {
            String cleanWord = word.word().trim();

            if (cleanWord.isBlank()) {
                continue;
            }

            String candidateFirstLine = appendWord(
                    firstLine.toString(),
                    cleanWord
            );

            if (candidateFirstLine.length() <= MAX_LINE_LENGTH
                    && secondLine.isEmpty()) {

                firstLine.setLength(0);
                firstLine.append(candidateFirstLine);
                cueEnd = word.end();
                continue;
            }

            String candidateSecondLine = appendWord(
                    secondLine.toString(),
                    cleanWord
            );
            if (candidateSecondLine.length() <= MAX_LINE_LENGTH) {
                secondLine.setLength(0);
                secondLine.append(candidateSecondLine);
                cueEnd = word.end();
                continue;
            }

            // The next Word will create the third row, end the old cue, start the new cue 
            cues.add(new SubtitleCue(
                    cueStart,
                    cueEnd,
                    cueText(firstLine, secondLine)
            ));

            firstLine.setLength(0);
            firstLine.append(cleanWord);

            secondLine.setLength(0);

            cueStart = word.start();
            cueEnd = word.end();
        }

        if (!firstLine.isEmpty()) {
            cues.add(new SubtitleCue(
                    cueStart,
                    cueEnd,
                    cueText(firstLine, secondLine)
            ));
        }

        return cues;
    }

    private String appendWord(String line, String word) {
        if (line.isBlank()) {
            return word;
        }

        return line + " " + word;
    }

    private String cueText(
            StringBuilder firstLine,
            StringBuilder secondLine
    ) {
        if (secondLine.isEmpty()) {
            return firstLine.toString();
        }

        return firstLine + "\n" + secondLine;
    }
}
