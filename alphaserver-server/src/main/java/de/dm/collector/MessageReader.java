package de.dm.collector;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.IOException;

import de.dm.ares.data.Index;
import de.dm.ares.data.LaneStatus;
import de.dm.ares.data.Message1Format;
import de.dm.ares.data.TimeStorage;
import de.dm.ares.data.TimeType;
import de.dm.ares.data.event.HeatListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageReader {
    private static final Logger log = LoggerFactory.getLogger(MessageReader.class);

    private TimeStorage times = new TimeStorage();

    private ByteArrayOutputStream bos = new ByteArrayOutputStream();
    private Message1Format finish;

    public static void main(String[] args) throws IOException {
        FileInputStream fis = new FileInputStream("dm2015-dat.dat");
        MessageReader mr = new MessageReader();
        int byt = fis.read();
        while (byt >= 0) {
            mr.push(byt);
            byt = fis.read();
        }
        fis.close();
        log.info("{}", mr.times);
    }

    public TimeStorage getTimeStorage() {
        return times;
    }

    public synchronized void setTimeStorage(TimeStorage ts) {
        if (ts == null) {
            throw new IllegalArgumentException("TimeStorage must not be null.");
        }
        times.moveListeners(ts);
        times = ts;
    }

    public void addHeatListener(HeatListener hl) {
        times.addHeatListener(hl);
    }

    private boolean active;

    public void push(int data) {
        if (data < 0) {
            return;
        }
        if (data != 4) {
            if (data == 1) {
                active = true;
            }
            if (active) {
                bos.write(data);
            }
        } else {
            if (bos.size() > 0) {
                finish = processMessage(bos.toByteArray(), finish);
            }
            bos.reset();
            active = false;
        }
    }

    public static Message1Format process1stMessage(byte[] data) {
        boolean invalid = false;

        LaneStatus status;
        switch (data[3]) {
        case '0':
            status = LaneStatus.NotUsed;
            break;
        case '1':
            status = LaneStatus.OfficialEnd;
            invalid = true;
            break;
        case '2':
            status = LaneStatus.RaceTimes;
            break;
        case '3':
            status = LaneStatus.ResultsOfTheRace;
            break;
        case '4':
            status = LaneStatus.ResultsWithBackupTimes;
            break;
        case '5':
            status = LaneStatus.ResultsOfThePreviousRace;
            break;
        case '6':
            status = LaneStatus.BackupOfThePreviousRace;
            break;
        case '9':
            status = LaneStatus.RunningTime;
            invalid = true;
            break;
        case ' ':
            status = LaneStatus.Emtpy;
            invalid = true;
            break;
        default:
            status = LaneStatus.Unkown;
            log.warn("Unknown lane status {}", data[3]);
            invalid = true;
            break;
        }

        TimeType timetype;
        switch (data[4]) {
        case 'S':
            timetype = TimeType.Start;
            invalid = true;
            break;
        case 'I':
            timetype = TimeType.Intermediate;
            invalid = true;
            break;
        case 'A':
            timetype = TimeType.Finish;
            break;
        case 'D':
            timetype = TimeType.StartingBlock;
            invalid = true;
            break;
        case 'R':
            timetype = TimeType.ReactionTime;
            invalid = true;
            break;
        default:
            timetype = TimeType.Unkown;
            log.warn("Unknown time type {}", data[4]);
            invalid = true;
            break;
        }

        Index index;
        switch (data[5]) {
        case 'C':
            index = Index.TimeCorrected;
            break;
        case 'E':
            index = Index.TimeErased;
            break;
        case 'I':
            index = Index.TimeInserted;
            break;
        case 'M':
            index = Index.ManualTime;
            break;
        case 'N':
            index = Index.NoTime;
            break;
        case 'T':
            index = Index.MissingPushButton;
            break;
        case '+':
            index = Index.StartingBlockAfterTouchPad;
            break;
        case '-':
            index = Index.StartingBlockBeforeTouchPad;
            break;
        case ' ':
            index = Index.Empty;
            break;
        default:
            index = Index.Unkown;
            log.warn("Unknown index {}", data[5]);
            invalid = true;
            break;
        }

        processLanes(data);

        String laps = "" + ((char) data[8]) + ((char) data[9]);
        String event = "" + ((char) data[10]) + ((char) data[11]) + ((char) data[12]);
        String heat = "" + ((char) data[13]) + ((char) data[14]);
        String place = "" + ((char) data[17]) + ((char) data[18]);

        log.debug("1st message: status {}, time type {}, index {}, laps {}, event {}, heat {}, place {}", status, timetype,
                index, laps.trim(), event.trim(), heat.trim(), place.trim());

        if (invalid) {
            return null;
        }

        return new Message1Format(status, timetype, index, toInt(laps), toInt(event), toInt(heat), toInt(place));
    }

    private static int toInt(String i) {
        try {
            return Integer.parseInt(i.trim());
        } catch (RuntimeException re) {
            return -1;
        }
    }

    private static double toDouble(String i) {
        try {
            return Double.parseDouble(i.trim());
        } catch (RuntimeException re) {
            return -1;
        }
    }

    private static int toTime(String t) {
        int result = 0;

        int i = t.indexOf(':');
        String m = "0";
        int min = 0;
        if (i > 0) {
            m = t.substring(0, i);
            min = toInt(m);
            if (min > 0) {
                result += 60 * min * 1000;
            }
        }
        String rest = t.substring(i + 1, t.length() - 1);
        double sek = toDouble(rest);
        if (sek > 0) {
            result += Math.round(sek * 1000);
        }

        // System.err.println(t + " -> " + result + " = " +
        // StringTools.zeitString(result / 10));
        // System.err.println(m + " : " + rest + " -> " + min + ":" + sek);

        return result;
    }

    public static void processLanes(byte[] data) {
        StringBuilder lanes = new StringBuilder();
        for (int x = 6; x < 8; x++) {
            byte b = (byte) (data[x] % 32);
            String s = "";
            for (int y = 0; y < 5; y++) {
                s = (b % 2 > 0 ? "+" : "-") + s;
                b = (byte) (b / 2);
            }
            lanes.append(s).append(' ');
        }
        log.debug("Lanes used: {}", lanes.toString().trim());
    }

    public void process2ndMessage(byte[] data, Message1Format message1) {
        String time = new String(data, 8, 12);
        String lane = "" + ((char) data[4]);
        String lap = "" + ((char) data[5]) + ((char) data[6]);

        log.debug("2nd message: lane {}, lap {}", lane, lap.trim());
        times.store(message1.getIndex(), message1.getTimeType(), message1.getEvent(), message1.getHeat(),
                toInt(lane) - 1, toTime(time), message1.getStatus());
    }

    public Message1Format processMessage(byte[] data, Message1Format message) {
        if (data.length < 4) {
            log.warn("Message too short: {} bytes", data.length);
            return null;
        }
        if ((data[0] == 1) && (data[1] == 18) && (data[2] == 57)) {
            return null;
        }

        if ((data[0] != 1) || (data[1] != 2) || (data[2] != 8)) {
            log.warn("Unknown message header");
            return null;
        }
        if (data[3] == 10) {
            if (message != null) {
                process2ndMessage(data, message);
            }
        } else {
            return process1stMessage(data);
        }
        return null;
    }
}
