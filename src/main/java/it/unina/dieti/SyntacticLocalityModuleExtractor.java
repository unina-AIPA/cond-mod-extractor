/* This file is part of the OWL API.
 * The contents of this file are subject to the LGPL License, Version 3.0.
 * Copyright 2014, The University of Manchester
 * 
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License along with this program.  If not, see http://www.gnu.org/licenses/.
 *
 * Alternatively, the contents of this file may be used under the terms of the Apache License, Version 2.0 in which case, the provisions of the Apache License Version 2.0 are applicable instead of those above.
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the License. You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and limitations under the License. */
package it.unina.dieti;

import com.clarkparsia.owlapi.modularity.locality.LocalityClass;
import com.clarkparsia.owlapi.modularity.locality.SyntacticLocalityEvaluator;
import org.semanticweb.owlapi.model.*;
import org.semanticweb.owlapi.model.parameters.Imports;
import org.semanticweb.owlapi.modularity.OntologySegmenter;
import org.semanticweb.owlapi.reasoner.NodeSet;
import org.semanticweb.owlapi.reasoner.OWLReasoner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import uk.ac.manchester.cs.owlapi.modularity.ModuleType;

import javax.annotation.Nonnull;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;

import static org.semanticweb.owlapi.util.OWLAPIPreconditions.checkNotNull;


/**
 * Implementation of module extraction based on syntactic locality.
 *
 * @author Thomas Schneider, School of Computer Science, University of
 *         Manchester
 */
public class SyntacticLocalityModuleExtractor implements OntologySegmenter {

    private static final Logger LOGGER = LoggerFactory.getLogger(SyntacticLocalityModuleExtractor.class);


    private static boolean INCLUDED=true;
    /**
     * Auxiliary inner class for the representation of the associated ontology
     * and all its sub-ontologies as arrays of axioms. Advantages: (1) quicker
     * set manipulation operations; (2) storage of all referenced entities of an
     * axiom once this axiom is dealt with.
     *
     * @author Thomas Schneider
     * @author School of Computer Science
     * @author University of Manchester
     */
    static class OntologyAxiomSet {

        /**
         * Array representing all axioms of the associated ontology.
         */
        @Nonnull
        final OWLAxiom[] ax;

        /**
         * Creates a new OntologyAxiomSet from a given set of axioms without
         * looking up the referenced entities.
         *
         * @param axs the list of axioms representing the ontology
         */
        OntologyAxiomSet(@Nonnull List<OWLAxiom> axs) {
            ax = axs.toArray(new OWLAxiom[axs.size()]);
        }


        /**
         * Returns the number of axioms in this set.
         *
         * @return the number of axioms in this set
         */
        public int size() {
            return ax.length;
        }

        /**
         * Returns some axiom from this set.
         *
         * @param i a number for an axiom
         * @return the i-th axiom in this set
         */
        @Nonnull
        public OWLAxiom getAxiom(int i) {
            return ax[i];
        }

        /**
         * Returns an array containing all axioms in this set.
         *
         * @return array containing all axioms in this set
         */
        @Nonnull
        public OWLAxiom[] getAllAxioms() {
            OWLAxiom[] toReturn = new OWLAxiom[ax.length];
            System.arraycopy(ax, 0, toReturn, 0, ax.length);
            return toReturn;
        }

        /**
         * Returns the set of axioms that is represented by some array of
         * Booleans.
         *
         * @param isIn an array of Booleans
         * @return the set of axioms represented by the specified array of
         * Booleans
         */
        @Nonnull
        public Set<OWLAxiom> getAxiomSet(boolean[] isIn) {
            HashSet<OWLAxiom> gas = new HashSet<>();
            for (int i = 0; i < isIn.length; i++) {
                if (isIn[i]) {
                    gas.add(ax[i]);
                }
            }
            return gas;
        }

        /**
         * Constructs an array of Booleans that represents a subset of this set.
         * The subset either equals this set (if init==true) or is the empty set
         * (if init==false).
         *
         * @param init determines the initial value of the subset
         * @return array of Booleans representing the specified subset
         */
        @Nonnull
        public boolean[] getSubset(boolean init) {
            boolean[] subset = new boolean[ax.length];
            for (int i = 0; i < ax.length; i++) {
                subset[i] = init;
            }
            return subset;
        }

        /**
         * Clones an array of Booleans that represents a subset of this set.
         *
         * @param oldSubset an array representing the original subset
         * @return an array representing the new subset
         */
        @Nonnull
        public boolean[] cloneSubset(boolean[] oldSubset) {
            boolean[] newSubset = new boolean[ax.length];
            System.arraycopy(oldSubset, 0, newSubset, 0, ax.length);
            return newSubset;
        }

        /**
         * Subset cardinality.
         *
         * @param subset the subset
         * @return the int
         */
        public int subsetCardinality(boolean[] subset) {
            int card = 0;
            for (int i = 0; i < ax.length; i++) {
                if (subset[i]) {
                    card++;
                }
            }
            return card;
        }

        /**
         * Transforms a subset of this set (represented by an array of Booleans)
         * into a set of axioms.
         *
         * @param subset an array representing the subset
         * @return a set of axioms
         */
        @Nonnull
        public Set<OWLAxiom> toSet(boolean[] subset) {
            HashSet<OWLAxiom> axs = new HashSet<>();
            for (int i = 0; i < ax.length; i++) {
                if (subset[i]) {
                    axs.add(ax[i]);
                }
            }
            return axs;
        }
    }

    /**
     * Type of module.
     */
    @Nonnull
    private ModuleType moduleType;
    /**
     * Represents the associated ontology.
     */
    private final OntologyAxiomSet ontologyAxiomSet;
    /**
     * The ontology.
     */
    @Nonnull
    private final OWLOntology rootOntology;
    @Nonnull
    private final OWLOntology ontology;
    /**
     * Represents the manager for the associated ontology.
     */
    private final OWLOntologyManager manager;
    /**
     * Number of workers *
     */
    private int WORKERS;
    /**
     * Number of workers *
     */
    private int OPT;
    /**
     * Represent the index of the first ABox axiom in the OntologyAxiomSet.ax
     */
    private static int index;
    /**
     * ABox axioms indexed by the entities occurring in their signature
     */
    static Map<OWLEntity, Set<Integer>> ABoxIndex;


    /**
     * Creates the ontology.
     *
     * @param man the man
     * @param ont the ont
     * @param axs the axs
     * @return the oWL ontology
     */
    @Nonnull
    private static OWLOntology createOntology(@Nonnull OWLOntologyManager man, @Nonnull OWLOntology ont,
                                              @Nonnull Set<OWLAxiom> axs) {
        try {
            return man.createOntology(axs);
        } catch (OWLOntologyCreationException e) {
            return ont;
        }
    }

    /**
     * Creates a new module extractor for a subset of a given ontology, its
     * manager, and a specified type of locality.
     *
     * @param man        the manager for the associated ontology
     * @param ont        the associated ontology
     * @param axs        the subset of the ontology as a set of axioms
     * @param moduleType the type of module this extractor will construct
     */
    public SyntacticLocalityModuleExtractor(@Nonnull OWLOntologyManager man, @Nonnull OWLOntology ont,
                                            @Nonnull List<OWLAxiom> axs, @Nonnull ModuleType moduleType) {
        this.moduleType = checkNotNull(moduleType, "moduleType cannot be null");
        manager = checkNotNull(man, "man cannot be null");
        rootOntology = checkNotNull(ont, "ont cannot be null");

        long begin = System.currentTimeMillis();
        ontologyAxiomSet = new OntologyAxiomSet(axs);
        long end = System.currentTimeMillis();
        //System.out.println("       OntologyAxiomSet Init time:  " + (end - begin) + "ms\n");

        ontology = ont;//checkNotNull(createOntology(man, ont, new HashSet<OWLAxiom>(axs)));

        /* Default number of workers */
        WORKERS = 8;//1;
        OPT = (ontology.getABoxAxioms(INCLUDED).size() > 0) ? 1 : 0;
    }

    /**
     * Creates a new module extractor for a given ontology, its manager, and a
     * specified type of locality.
     *
     * @param man        the manager for the associated ontology
     * @param ont        the associated ontology
     * @param moduleType the type of module this extractor will construct
     */
    public SyntacticLocalityModuleExtractor(@Nonnull OWLOntologyManager man, @Nonnull OWLOntology ont,
                                            @Nonnull ModuleType moduleType) {
        this(man, ont, asAxiomList(ont), moduleType);

    }


    public SyntacticLocalityModuleExtractor(@Nonnull OWLOntologyManager man, @Nonnull OWLOntology ont,
                                            @Nonnull ModuleType moduleType, int workers) {
        this(man, ont, asAxiomList(ont), moduleType);

        /* Default number of workers */
        this.WORKERS = workers;

    }


    @Nonnull
    private static Set<OWLAxiom> asAxiomSet(OWLOntology ont) {
        Set<OWLAxiom> axs = new HashSet<>(ont.getAxioms());
        for (OWLOntology importedOnt : ont.getImportsClosure()) {
            axs.addAll(importedOnt.getAxioms());
        }
        return axs;
    }

    @Nonnull
    private static List<OWLAxiom> asAxiomList(OWLOntology ont) {
        long begin = System.currentTimeMillis();

        List<OWLAxiom> axs = new ArrayList(ont.getTBoxAxioms(INCLUDED));
        axs.addAll(ont.getRBoxAxioms(INCLUDED));

        long end = System.currentTimeMillis();
        //System.out.println("       asAxiomList time:  " + (end - begin) + "ms\n");

        begin = System.currentTimeMillis();

        ABoxIndex = new HashMap<>();
        index = axs.size();

        Set<OWLAxiom> ABoxAxioms = ont.getABoxAxioms(INCLUDED);
        for (OWLAxiom ax : ABoxAxioms) {
            for (OWLEntity entity : ax.getIndividualsInSignature()) {// ax.getSignature()) {
                if (!ABoxIndex.containsKey(entity)) {
                    ABoxIndex.put(entity, new HashSet<Integer>());
                }
                ABoxIndex.get(entity).add(axs.size());
            }
            axs.add(ax);
        }
        end = System.currentTimeMillis();
        //System.out.println("       ABoxIndex time:  " + (end - begin) + "ms\n");

        return axs;
    }

    /**
     * Changes the module type for this extractor without deleting the stored
     * referenced entities.
     *
     * @param moduleType the new type of module
     */
    public void setModuleType(@Nonnull ModuleType moduleType) {
        this.moduleType = checkNotNull(moduleType, "moduleType cannot be null");
    }

    /**
     * Returns the module type for this extractor.
     *
     * @return module type for this extractor
     */
    @Nonnull
    public ModuleType getModuleType() {
        return moduleType;
    }

    /**
     * This auxiliary method extracts a module from a given sub-ontology of the
     * associated ontology for a given signature and locality type. The module
     * will contain only logical axioms, no annotation or declaration axioms.
     * The sub-ontology and module are represented as arrays of Booleans.
     * <p/>
     * This method is (if necessary, iteratively) called by the public method
     * extract.
     *
     * @param subOnt        an array of Booleans representing the sub-ontology
     * @param signature     the seed signature (set of entities) for the module; on return of
     *                      the method, this will contain the signature of the module
     * @param localityClass the type of locality
     * @param verbose       a flag for verbose output (test purposes)
     * @return an array of Booleans representing the module
     */
    @Nonnull
    boolean[] extractLogicalAxioms(@Nonnull boolean[] subOnt, @Nonnull Set<OWLEntity> signature,
                                   @Nonnull LocalityClass localityClass, boolean verbose) {
        boolean[] mod = ontologyAxiomSet.getSubset(false);
        boolean[] q2 = ontologyAxiomSet.cloneSubset(subOnt);
        SyntacticLocalityEvaluator sle = new SyntacticLocalityEvaluator(localityClass);
        boolean change = true;
        int loopNumber = 0;
        while (change) {
            change = false;
            loopNumber++;
            if (verbose) {
                LOGGER.info("  Loop {}", loopNumber);
            }
            int count = 0;
            for (int i = 0; i < q2.length; i += 1) {
                if (q2[i]) {
                    if (!sle.isLocal(ontologyAxiomSet.getAxiom(i), signature)) {
                        if (verbose) {
                            LOGGER.info("      Non-local axiom:   {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
                                    .toString()));
                        }
                        mod[i] = true;
                        count++;
                        q2[i] = false;
                        int oldSize = signature.size();
                        signature.addAll(ontologyAxiomSet.getAxiom(i).getSignature());
                        // only triggering a change when the signature has
                        // changed doesn't improve performance
                        if (signature.size() > oldSize) {
                            //System.out.println("new:" + signature.size() + " old:" + oldSize);
                            change = true;
                            if (verbose) {
                                LOGGER.info("    New signature:   {}", signature);
                            }
                        }
                    } else {
                        if (verbose) {
                            LOGGER.info("      Local axiom:       {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
                                    .toString()));
                        }
                    }
                }
            }
            //System.out.println("      Added Axioms:      " + count);
        }
        System.out.println("      LOOP:      " + loopNumber + "\n\n");  /* Changed - Iliana */
        return mod;
    }

    @Nonnull
    boolean[] extractLogicalAxiomsMT(@Nonnull boolean[] subOnt, @Nonnull Set<OWLEntity> signature,
                                     @Nonnull LocalityClass localityClass, boolean verbose) {
        long begin = System.currentTimeMillis();

        //WORKERS = 1;
        boolean[] mod = ontologyAxiomSet.getSubset(false);
        boolean[] q2 = ontologyAxiomSet.cloneSubset(subOnt);
        //SyntacticLocalityEvaluator sle = ;
        boolean change = true;
        int loopNumber = 0;
        while (change) {
            change = false;
            loopNumber++;
            if (verbose) {
                LOGGER.info("  Loop {}", loopNumber);
            }

            int oldSize = signature.size();
            int units = subOnt.length / WORKERS;
            AxiomProcessor[] threads = new AxiomProcessor[WORKERS];
            List<Future<Set<OWLEntity>>> submit = new ArrayList<>(WORKERS);
            int start;
            int end = 0;

            for (int i = 0; i < WORKERS; i++) {
                int temp = end;
                end += units;
                if (i + 1 == WORKERS) {
                    end = subOnt.length;
                }
                start = temp;
                threads[i] = new AxiomProcessor(verbose, new SyntacticLocalityEvaluator(localityClass), signature, mod, q2, start, end);
                //threads[i].start();
                submit.add(Application.POOL.submit(threads[i]));
            }

            for (Future<Set<OWLEntity>> future : submit) {
                try {
                    future.get();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }

            /*
            for(AxiomProcessor thread: threads) {
                try {
                    thread.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
            */
            // only triggering a change when the signature has
            // changed doesn't improve performance
            if (signature.size() > oldSize) {
                change = true;
                //System.out.println("new:" + signature.size() + " old:" + oldSize);
                if (verbose) {
                    LOGGER.info("    New signature:   {}", signature);
                }
            }

            /*
            for(int i = 0; i < WORKERS; i++) {
                signature.addAll(threads[i].getUpdate());
            }
            */
        }
        long end = System.currentTimeMillis();
        //System.out.println("      LOOP:      " + loopNumber + "         in  " + (end - begin) + "ms\n");
        //System.out.println("      LOOP:      " + loopNumber);
        return mod;
    }


    @Nonnull
    boolean[] extractLogicalAxiomsMTBot(@Nonnull boolean[] subOnt, @Nonnull Set<OWLEntity> signature,
                                        @Nonnull LocalityClass localityClass, boolean verbose) {
        //WORKERS = 1;

        boolean[] mod = ontologyAxiomSet.getSubset(false);
        boolean[] q2 = ontologyAxiomSet.cloneSubset(subOnt);

        Set<OWLEntity> ABoxSig = new HashSet<>();
        /*
        for (OWLEntity entity : signature) {
            if (ABoxIndex.containsKey(entity)) {
                for (Integer i : ABoxIndex.get(entity)) {
                    if (q2[i]) {
                        ABoxSig.addAll(ontologyAxiomSet.getAxiom(i).getSignature());
                        mod[i] = true;
                    }
                }
            }
        }
        signature.addAll(ABoxSig);
        */

        while (true) {

            int initSize = signature.size();

            boolean change = true;
            int loopNumber = 0;
            while (change) {
                change = false;
                loopNumber++;
                if (verbose) {
                    LOGGER.info("  Loop {}", loopNumber);
                }

                int oldSize = signature.size();
                AxiomProcessor[] threads = new AxiomProcessor[WORKERS];
                List<Future<Set<OWLEntity>>> submit = new ArrayList<>(WORKERS);

                /* only TBox axioms are considered */
                int units = index / WORKERS;
                int start;
                int end = 0;
                for (int i = 0; i < WORKERS; i++) {
                    int temp = end;
                    end += units;
                    if (i + 1 == WORKERS) {
                        end = index;
                    }
                    start = temp;
                    threads[i] = new AxiomProcessor(verbose, new SyntacticLocalityEvaluator(localityClass), signature, mod, q2, start, end);
                    submit.add(Application.POOL.submit(threads[i]));
                }

                for (Future<Set<OWLEntity>> future : submit) {
                    try {
                        future.get();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }

                // only triggering a change when the signature has
                // changed doesn't improve performance
                if (signature.size() > oldSize) {
                    change = true;
                    if (verbose) {
                        LOGGER.info("    New signature:   {}", signature);
                    }
                }
            }
            //System.out.println("      LOOP:      " + loopNumber);

            Set<OWLEntity> ABoxSig_I;
            //Set<OWLEntity> sig = new HashSet<>(signature); Modified!!
            Set<OWLEntity> sig = new HashSet<>();
            for(OWLEntity e:signature)
                if(e instanceof OWLNamedIndividual) sig.add(e);
            while (true) {
                ABoxSig_I = new HashSet<>();
                for (OWLEntity entity : sig) {
                    if (ABoxIndex.containsKey(entity)) {
                        for (Integer i : ABoxIndex.get(entity)) {
                            try {
                                if (!mod[i] && q2[i]) {
                                    //ABoxSig_I.addAll(ontologyAxiomSet.getAxiom(i).getSignature()); Modified!!
                                    Set<OWLEntity> tmp_sig=ontologyAxiomSet.getAxiom(i).getSignature();
                                    signature.addAll(tmp_sig);
                                    for(OWLEntity e:tmp_sig)
                                        if(e instanceof OWLNamedIndividual)
                                            ABoxSig_I.add(e);


                                    mod[i] = true;
                                }
                            }
                            catch (ArrayIndexOutOfBoundsException ex) {
                                //System.out.println("i: " + i + "   mod length: " + mod.length + "   q2 length: " + q2.length);
                                //throw new RuntimeException(ex);
                            }
                        }
                    }
                }

                if (ABoxSig_I.isEmpty()) break;
                //signature.addAll(ABoxSig_I); Modified!!
                sig = ABoxSig_I;
            }


            if (initSize >= signature.size()) break;
        }


        return mod;
    }

    class AxiomProcessor implements Callable<Set<OWLEntity>> {//extends Thread {
        boolean verbose;

        SyntacticLocalityEvaluator sle;
        Set<OWLEntity> signature;

        boolean[] mod;
        boolean[] subOnt;

        Set<OWLEntity> update;
        //boolean change = false;

        final int start;
        final int end;

        public AxiomProcessor(boolean verbose, SyntacticLocalityEvaluator sle, Set<OWLEntity> signature, boolean[] mod, boolean[] subOnt,
                              int start, int end) {
            this.verbose = verbose;
            this.sle = sle;
            this.signature = signature;
            this.mod = mod;
            this.subOnt = subOnt;
            this.start = start;
            this.end = end;

            this.update = new HashSet<>();

        }

        /*
        public Set<OWLEntity> getUpdate() {
            return update;
        }
        */

        private void processAxioms(int start, int end) {
            for (int i = start; i < end; i++) {
                if (subOnt[i]) {
                    if (!sle.isLocal(ontologyAxiomSet.getAxiom(i), signature)) {
                        if (verbose) {
                            LOGGER.info("      Non-local axiom:   {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
                                    .toString()));
                        }
                        mod[i] = true;
                        subOnt[i] = false;

                        //System.out.println(ontologyAxiomSet.getAxiom(i));

                        signature.addAll(ontologyAxiomSet.getAxiom(i).getSignature());
                    } else {
                        if (verbose) {
                            LOGGER.info("      Local axiom:       {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
                                    .toString()));
                        }
                    }
                }
            }
            //return change;
        }


        /**
         * WITHOUT CONCURRENT ACCESSES TO THE SIGNATURE ***
         * <p/>
         * private void processAxiomsNCA(int start, int end) {
         * for (int i = start; i < end; i += 1) {
         * if (subOnt[i]) {
         * if (!sle.isLocal(ontologyAxiomSet.getAxiom(i), signature)) {
         * if (verbose) {
         * LOGGER.info("      Non-local axiom:   {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
         * .toString()));
         * }
         * mod[i] = true;
         * subOnt[i] = false;
         * //int oldSize = signature.size();
         * //signature.addAll(ontologyAxiomSet.getAxiom(i).getSignature());
         * <p/>
         * update.addAll(ontologyAxiomSet.getAxiom(i).getSignature());
         * // only triggering a change when the signature has
         * // changed doesn't improve performance
         * /*
         * if (signature.size() > oldSize) {
         * change = true;
         * if (verbose) {
         * LOGGER.info("    New signature:   {}", signature);
         * }
         * }
         * <p/>
         * <p/>
         * } else {
         * if (verbose) {
         * LOGGER.info("      Local axiom:       {}", minusOntologyURI(ontologyAxiomSet.getAxiom(i)
         * .toString()));
         * }
         * }
         * }
         * }
         * //return change;
         * }
         */


        /*
        @Override
        public void run() {
            processAxioms(start, end);
        }
        */
        @Override
        public Set<OWLEntity> call() throws Exception {
            processAxioms(start, end);
            return update;
        }
    }

    /**
     * This method extracts a module from a given sub-ontology of the associated
     * ontology for a given signature and locality type. The module will only
     * contain logical axioms, no annotation or declaration axioms. The
     * sub-ontology and module are represented as sets of axioms.
     *
     * @param subOnt        a set of axioms representing the sub-ontology
     * @param signature     the seed signature (set of entities) for the module; on return of
     *                      the method, this will contain the signature of the module
     * @param localityClass the type of locality
     * @param verbose       a flag for verbose output (test purposes)
     * @return a set of axioms representing the module
     */
    @Nonnull
    Set<OWLAxiom> extract(@Nonnull Set<OWLAxiom> subOnt, @Nonnull Set<OWLEntity> signature,
                          @Nonnull LocalityClass localityClass, boolean verbose) {
        HashSet<OWLAxiom> mod = new HashSet<>();
        HashSet<OWLAxiom> q2 = new HashSet<>(subOnt);
        SyntacticLocalityEvaluator sle = new SyntacticLocalityEvaluator(localityClass);
        boolean change = true;
        int loopNumber = 0;
        while (change) {
            change = false;
            loopNumber++;
            if (verbose) {
                LOGGER.info("  Loop {}", loopNumber);
            }
            HashSet<OWLAxiom> q2remove = new HashSet<>();
            for (OWLAxiom ax : q2) {
                if (!sle.isLocal(ax, signature)) {
                    if (verbose) {
                        LOGGER.info("      Non-local axiom:   {}", minusOntologyURI(ax.toString()));
                    }
                    mod.add(ax);
                    q2remove.add(ax);
                    int oldSize = signature.size();
                    signature.addAll(ax.getSignature());
                    // only triggering a change when the signature has changed
                    // doesn't improve performance
                    if (signature.size() > oldSize) {
                        change = true;
                        if (verbose) {
                            LOGGER.info("    New signature:   {}", signature);
                        }
                    }
                } else {
                    if (verbose) {
                        LOGGER.info("      Local axiom:       {}", minusOntologyURI(ax.toString()));
                    }
                }
            }
            q2.removeAll(q2remove);
        }
        return mod;
    }

    /**
     * This method enriches a module that contains only logical axioms with all
     * necessary entity declaration axioms, entity annotation axioms, and axiom
     * annotation axioms. The module and enriched module are represented as sets
     * of axioms.
     *
     * @param module  a set of axioms representing the original module
     * @param sig     a set of entities representing the signature of the original
     *                module
     * @param verbose a flag for verbose output (test purposes)
     * @return a set of axioms representing the enriched module
     */
    @Nonnull
    Set<OWLAxiom> enrich(@Nonnull Set<OWLAxiom> module, @Nonnull Set<OWLEntity> sig, boolean verbose) {
        Set<OWLAxiom> enrichedModule = new HashSet<>(module);
        if (verbose) {
            LOGGER.info("\nEnriching with declaration axioms, annotation axioms, same/different individual axioms ...");
        }
        // Adding all entity declaration axioms
        // Adding all entity annotation axioms
        for (OWLEntity entity : sig) {
            assert entity != null;
            Set<OWLDeclarationAxiom> declarationAxioms = ontology.getDeclarationAxioms(entity);
            enrichedModule.addAll(declarationAxioms);
            if (verbose) {
                for (OWLDeclarationAxiom declarationAxiom : declarationAxioms) {
                    LOGGER.info("  Added entity declaration axiom:   {}", minusOntologyURI(declarationAxiom
                            .toString()));
                }
            }
        }
        Set<IRI> iris = new HashSet<>(sig.size());
        for (OWLEntity i : sig) {
            iris.add(i.getIRI());
        }
        for (OWLAnnotationAssertionAxiom annotation : ontology.getAxioms(AxiomType.ANNOTATION_ASSERTION)) {
            if (iris.contains(annotation.getSubject())) {
                enrichedModule.add(annotation);
                if (verbose) {
                    LOGGER.info("  Added entity annotation axiom:   {}", minusOntologyURI(annotation.toString()));
                }
            }
        }
        // Adding all same-individuals axioms
        // Adding all different-individuals axioms
        for (OWLEntity entity : sig) {
            if (OWLNamedIndividual.class.isAssignableFrom(entity.getClass())) {
                OWLIndividual individual = (OWLIndividual) entity;
                Set<OWLSameIndividualAxiom> sameIndividualAxioms = ontology.getSameIndividualAxioms(individual);
                enrichedModule.addAll(sameIndividualAxioms);
                if (verbose) {
                    for (OWLSameIndividualAxiom sameIndividualAxiom : sameIndividualAxioms) {
                        LOGGER.info("  Added same individual axiom:   {}", minusOntologyURI(sameIndividualAxiom
                                .toString()));
                    }
                }
                Set<OWLDifferentIndividualsAxiom> differentIndividualAxioms = ontology.getDifferentIndividualAxioms(
                        individual);
                enrichedModule.addAll(differentIndividualAxioms);
                if (verbose) {
                    for (OWLDifferentIndividualsAxiom differentIndividualsAxiom : differentIndividualAxioms) {
                        LOGGER.info("  Added different individual axiom:   {}", minusOntologyURI(
                                differentIndividualsAxiom.toString()));
                    }
                }
            }
        }
        return enrichedModule;
    }

    /**
     * Minus ontology uri.
     *
     * @param s the s
     * @return the string
     */
    @Nonnull
    String minusOntologyURI(@Nonnull String s) {
        String uri = manager.getOntologyDocumentIRI(rootOntology) + "#";
        return s.replace(uri, "").replace("<", "").replace(">", "");
    }

    /**
     * Output signature.
     *
     * @param preamble the preamble
     * @param sig      the sig
     * @param verbose  the verbose
     */
    void outputSignature(@Nonnull String preamble, @Nonnull Set<OWLEntity> sig, boolean verbose) {
        if (verbose) {
            LOGGER.info(preamble);
            for (OWLEntity ent : sig) {
                LOGGER.info("  {}", minusOntologyURI(ent.toString()));
            }
        }
    }

    /**
     * Extract unnested module.
     *
     * @param sig     the sig
     * @param cls     the cls
     * @param verbose the verbose
     * @return the sets the
     */
    @Nonnull
    Set<OWLAxiom> extractUnnestedModule(@Nonnull Set<OWLEntity> sig, @Nonnull LocalityClass cls, boolean verbose) {
        outputSignature("\nExtracting " + cls + " module for the following seed signature ... ", sig, verbose);
        boolean[] subOnt = ontologyAxiomSet.getSubset(true);
        Set<OWLEntity> signature = //new HashSet<>(sig);
                Collections.newSetFromMap(new ConcurrentHashMap<OWLEntity, Boolean>());
        signature.addAll(sig);
        boolean[] module = (OPT==1)? extractLogicalAxiomsMTBot(subOnt, signature, cls, verbose) :
                extractLogicalAxiomsMT(subOnt, signature, cls, verbose);
        Set<OWLAxiom> moduleAsSet = ontologyAxiomSet.toSet(module);
        return enrich(moduleAsSet, signature, verbose);
    }

    /**
     * Super or sub classes.
     *
     * @param superOrSubClassLevel the super or sub class level
     * @param superVsSub           the super vs sub
     * @param reasoner             the reasoner
     * @param classesInSig         the classes in sig
     * @return the sets the
     */
    @Nonnull
    static Set<OWLClass> SuperOrSubClasses(int superOrSubClassLevel, boolean superVsSub, @Nonnull OWLReasoner reasoner,
                                           @Nonnull Set<OWLClass> classesInSig) {
        Set<OWLClass> superOrSubClasses = new HashSet<>();
        if (superOrSubClassLevel < 0) {
            for (OWLClassExpression ent : classesInSig) {
                NodeSet<OWLClass> nodes;
                if (superVsSub) {
                    nodes = reasoner.getSuperClasses(ent, false);
                } else {
                    nodes = reasoner.getSubClasses(ent, false);
                }
                superOrSubClasses.addAll(nodes.getFlattened());
            }
        } else if (superOrSubClassLevel > 0) {
            Queue<OWLClass> toBeSuClassedNow;
            Queue<OWLClass> toBeSuClassedNext = new LinkedList<>(classesInSig);
            Queue<OWLClass> suClassesToBeAdded = new LinkedList<>();
            for (int i = 0; i < superOrSubClassLevel; i++) {
                toBeSuClassedNow = toBeSuClassedNext;
                toBeSuClassedNext = new LinkedList<>();
                for (OWLClassExpression ce : toBeSuClassedNow) {
                    Set<OWLClass> suClasses;
                    if (superVsSub) {
                        suClasses = reasoner.getSuperClasses(ce, true).getFlattened();
                    } else {
                        suClasses = reasoner.getSubClasses(ce, true).getFlattened();
                    }
                    for (OWLClass suClass : suClasses) {
                        if (!classesInSig.contains(suClass) && !suClassesToBeAdded.contains(suClass)) {
                            toBeSuClassedNext.add(suClass);
                            suClassesToBeAdded.add(suClass);
                        }
                    }
                }
            }
            superOrSubClasses.addAll(suClassesToBeAdded);
        }
        return superOrSubClasses;
    }

    /**
     * Enrich signature.
     *
     * @param sig             the sig
     * @param superClassLevel the super class level
     * @param subClassLevel   the sub class level
     * @param reasoner        the reasoner
     * @return the sets the
     */
    @Nonnull
    Set<OWLEntity> enrichSignature(@Nonnull Set<OWLEntity> sig, int superClassLevel, int subClassLevel,
                                   OWLReasoner reasoner) {
        Set<OWLEntity> enrichedSig = new HashSet<>(sig);
        Set<OWLClass> classesInSig = new HashSet<>();
        for (OWLEntity ent : sig) {
            if (OWLClass.class.isAssignableFrom(ent.getClass())) {
                classesInSig.add((OWLClass) ent);
            }
        }
        if (superClassLevel != 0) {
            enrichedSig.addAll(SuperOrSubClasses(superClassLevel, true, reasoner, classesInSig));
        }
        if (subClassLevel != 0) {
            enrichedSig.addAll(SuperOrSubClasses(subClassLevel, false, reasoner, classesInSig));
        }
        return enrichedSig;
    }

    /*
    private int opt;
    public Set<OWLAxiom> extract(Set<OWLEntity> signature, int opt) {
        this.opt = opt;
        return extract(signature, 0, 0, null, false);
    }
    */
    @Override
    public Set<OWLAxiom> extract(Set<OWLEntity> signature) {
        return extract(signature, 0, 0, null, false);
    }

    @Override
    public Set<OWLAxiom> extract(Set<OWLEntity> signature, int superClassLevel, int subClassLevel,
                                 OWLReasoner reasoner) {
        return extract(signature, superClassLevel, subClassLevel, reasoner, false);
    }

    /**
     * Extracts a module from the associated ontology for a given signature and
     * the associated module type, and returns the module as a set of axioms.
     * The seed signature (set of entities) which determines the module is the
     * specified signature plus possibly all superclasses and/or subclasses of
     * the classes therein. Sub-/superclasses are determined using the specified
     * reasoner. The module will include annotation and declaration axioms for
     * all entities and axioms in it.
     *
     * @param sig             the seed signature (set of entities) for the module
     * @param superClassLevel determines whether superclasses are added to the signature before
     *                        segment extraction, see below for admissible values
     * @param subClassLevel   determines whether subclasses are added to the signature before
     *                        segment extraction<br>
     *                        Admissible values for superClassLevel (analogously for
     *                        subClassLevel):
     *                        <ul>
     *                        <li>If superClassLevel greater than 0, then all classes C are
     *                        included for which the class hierarchy computed by the reasoner
     *                        contains a path of length at most superClassLevel downwards from C
     *                        to some class from the signature.</li>
     *                        <li>If superClassLevel = 0, then no super-/subclasses are added.
     *                        </li>
     *                        <li>If superClassLevel lesser than 0, then all direct and indirect
     *                        super-/subclasses of any class in the signature are added.</li>
     *                        </ul>
     * @param reasoner        the reasoner to determine super-/subclasses. This can be an
     *                        arbitrary reasoner, including a ToldClassHierarchyReasoner. It
     *                        must have loaded the ontology. Can be null if superClassLevel and
     *                        subClassLevel are 0.
     * @param verbose         true if verbose output is required
     * @return the module
     */
    @Nonnull
    public Set<OWLAxiom> extract(@Nonnull Set<OWLEntity> sig, int superClassLevel, int subClassLevel,
                                 OWLReasoner reasoner, boolean verbose) {
        Set<OWLEntity> enrichedSig = enrichSignature(sig, superClassLevel, subClassLevel, reasoner);
        switch (moduleType) {
            case TOP:
                return extractUnnestedModule(enrichedSig, LocalityClass.TOP_TOP, verbose);
            case BOT:
                return extractUnnestedModule(enrichedSig, LocalityClass.BOTTOM_BOTTOM, verbose);
            case STAR:
                long begin = System.currentTimeMillis();

                boolean[] subOnt = ontologyAxiomSet.getSubset(true);
                boolean nextStepNecessary = true;
                boolean inFirstStep = true;
                LocalityClass localityClass = LocalityClass.BOTTOM_BOTTOM;
                Set<OWLEntity> seedSig = //new HashSet<>(enrichedSig);
                        Collections.newSetFromMap(new ConcurrentHashMap<OWLEntity, Boolean>());
                seedSig.addAll(enrichedSig);

                long end = System.currentTimeMillis();
                //System.out.println("     Before Time:  " + (end - begin) + "ms\n");
                while (nextStepNecessary) {
                    begin = System.currentTimeMillis();

                    outputSignature("\nExtracting " + localityClass + " module for the following seed signature: ",
                            enrichedSig, verbose);
                    int previousModuleSize = ontologyAxiomSet.subsetCardinality(subOnt);
                    seedSig = //new HashSet<>(enrichedSig);
                            Collections.newSetFromMap(new ConcurrentHashMap<OWLEntity, Boolean>());
                    seedSig.addAll(enrichedSig);
                /* Changed - Iliana */
                    //subOnt = extractLogicalAxioms(subOnt, seedSig, localityClass, verbose);


                    if (OPT==1) {
                        subOnt = (localityClass == LocalityClass.BOTTOM_BOTTOM) ? extractLogicalAxiomsMTBot(subOnt, seedSig, localityClass, verbose) :
                                extractLogicalAxiomsMT(subOnt, seedSig, localityClass, verbose);
                    } else {
                        subOnt = extractLogicalAxiomsMT(subOnt, seedSig, localityClass, verbose);
                    }


                    if (ontologyAxiomSet.subsetCardinality(subOnt) == previousModuleSize && !inFirstStep) {
                        nextStepNecessary = false;
                    }
                    inFirstStep = false;
                    if (localityClass == LocalityClass.BOTTOM_BOTTOM) {
                        localityClass = LocalityClass.TOP_TOP;
                    } else {
                        localityClass = LocalityClass.BOTTOM_BOTTOM;
                    }

                    end = System.currentTimeMillis();
                    //System.out.println("     Time:  " + (end - begin) + "ms\n");
                }
                Set<OWLAxiom> moduleAsSet = ontologyAxiomSet.toSet(subOnt);
                return enrich(moduleAsSet, seedSig, verbose);
            default:
                throw new OWLRuntimeException("Unsupported module type: " + moduleType);
        }
    }

    @Override
    public OWLOntology extractAsOntology(Set<OWLEntity> signature, IRI iri) throws OWLOntologyCreationException {
        return extractAsOntology(signature, iri, 0, 0, null, false);
    }

    @Override
    public OWLOntology extractAsOntology(Set<OWLEntity> signature, IRI iri, int superClassLevel, int subClassLevel,
                                         OWLReasoner reasoner) throws OWLOntologyCreationException {
        return extractAsOntology(signature, iri, superClassLevel, subClassLevel, reasoner, false);
    }

    /**
     * Extract as ontology.
     *
     * @param signature       the signature
     * @param iri             the iri
     * @param superClassLevel the super class level
     * @param subClassLevel   the sub class level
     * @param reasoner        the reasoner
     * @param verbose         the verbose
     * @return the oWL ontology
     * @throws OWLOntologyCreationException the oWL ontology creation exception
     */
    @Nonnull
    OWLOntology extractAsOntology(@Nonnull Set<OWLEntity> signature, @Nonnull IRI iri, int superClassLevel,
                                  int subClassLevel, OWLReasoner reasoner, boolean verbose) throws OWLOntologyCreationException {
        Set<OWLAxiom> axs = extract(signature, superClassLevel, subClassLevel, reasoner, verbose);
        OWLOntology newOnt = manager.createOntology(iri);
        LinkedList<AddAxiom> addaxs = new LinkedList<>();
        for (OWLAxiom ax : axs) {
            assert ax != null;
            addaxs.add(new AddAxiom(newOnt, ax));
        }
        manager.applyChanges(addaxs);
        return newOnt;
    }
}
