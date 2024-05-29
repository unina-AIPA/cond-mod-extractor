package it.unina.dieti;

import java.util.ArrayList;
import java.util.Collections;

class StatisticsBuilder {
    ArrayList<Long> points;

    public StatisticsBuilder() {
        points = new ArrayList<Long>();
    }

    public class Statistics {
        public double Average;
        public double StdDev;
        public long Median;

        public Statistics(double a, double s, long m) {
            this.Average = a;
            this.StdDev = s;
            this.Median = m;
        }

        public String toString() {
            return Average + "+/-" + StdDev + " " + Median;
        }

        public String latexPrint() {
            return Average + "/" + StdDev + "/" + Median;
        }
    };


    public void addData(long data) {
        points.add(data);
    }

    public Statistics computeStatistics() {
        int pointsLen = points.size();
        if (points.isEmpty()) {
            return new Statistics(0, 0, 0);
        }
        Collections.sort(points);
        long acc = 0;
        for (int i = 0; i < pointsLen; i++) {
            acc += points.get(i);
        }
        double Average = ((double) acc) / pointsLen;

        double quadAcc = 0;
        for (int i = 0; i < pointsLen; i++) {
            quadAcc += Math.pow(points.get(i) - Average, 2);
        }
        double StdDev = Math.sqrt(quadAcc / (pointsLen - 1));
        long Median = points.get(pointsLen/2);

        return new Statistics(Average, StdDev, Median);
    }
};

