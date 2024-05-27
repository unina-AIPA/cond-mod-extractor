package it.unina.dieti;

import java.util.ArrayList;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.EOFException;


public class TestCaseSerialization {
    public static ArrayList<TestCase> readTestSuite(String filename) throws ClassNotFoundException, FileNotFoundException, IOException {
        ArrayList<TestCase> testSuite = new ArrayList<TestCase>();
        FileInputStream filestream = new FileInputStream(filename);
        ObjectInputStream objectstream = new ObjectInputStream(filestream);

        boolean keepReading = true;
        while (keepReading) {
            try {
                TestCase test = (TestCase) objectstream.readObject();
                if (test != null) {
                    testSuite.add(test);
                }
                else {
                    keepReading = false;
                }
            } catch (EOFException e) {
                keepReading = false;
            }
        }
        objectstream.close();
        return testSuite;
    }

    public static void writeTestSuite(String filename, ArrayList<TestCase> tests) throws ClassNotFoundException, FileNotFoundException, IOException {
        FileOutputStream filestream = new FileOutputStream(filename);
        ObjectOutputStream objectstream = new ObjectOutputStream(filestream);
        for (TestCase test : tests) {
            objectstream.writeObject(test);
        }
        objectstream.flush();
        objectstream.close();
    }
}
