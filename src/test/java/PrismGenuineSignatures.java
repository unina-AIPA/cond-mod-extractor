import java.io.File;
import java.io.FileNotFoundException;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.TimerTask;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.semanticweb.owlapi.apibinding.OWLManager;
import org.semanticweb.owlapi.model.*;

import uk.ac.manchester.cs.owlapi.modularity.ModuleType;
import uk.ac.manchester.cs.owlapi.modularity.SyntacticLocalityModuleExtractor;
import uk.ac.ox.cs.JRDFox.JRDFStoreException;
import uk.ac.ox.cs.prism.PrisM;
import uk.ac.ox.cs.prism.PrisM.InseparabilityRelation;
import uk.ac.ox.cs.prism.util.Utility_PrisM;

///////////////////////////////////////

import java.util.Collection;

import java.util.Iterator;

import org.semanticweb.HermiT.Configuration;
import org.semanticweb.HermiT.model.Atom;
import org.semanticweb.HermiT.model.DLClause;
import org.semanticweb.HermiT.model.DLOntology;
import org.semanticweb.HermiT.structural.OWLClausification;
import org.semanticweb.owlapi.model.OWLAxiom;
import org.semanticweb.owlapi.model.OWLDataFactory;
import org.semanticweb.owlapi.model.OWLDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLDataPropertyRangeAxiom;
import org.semanticweb.owlapi.model.OWLDifferentIndividualsAxiom;
import org.semanticweb.owlapi.model.OWLIndividualAxiom;
import org.semanticweb.owlapi.model.OWLNegativeDataPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLNegativeObjectPropertyAssertionAxiom;
import org.semanticweb.owlapi.model.OWLOntology;
import org.semanticweb.owlapi.model.OWLOntologyCreationException;
import org.semanticweb.owlapi.model.OWLOntologyManager;
import org.semanticweb.owlapi.model.OWLSameIndividualAxiom;
import org.semanticweb.owlapi.model.OWLSubPropertyChainOfAxiom;
import org.semanticweb.owlapi.model.OWLTransitiveObjectPropertyAxiom;
import uk.ac.ox.cs.pagoda.approx.RLPlusOntology;
import uk.ac.ox.cs.pagoda.constraints.NullaryBottom;
import uk.ac.ox.cs.pagoda.owl.OWLHelper;
import uk.ac.ox.cs.prism.RedundantAxiomRepairer;

//////////////////////////////////////




public class PrismGenuineSignatures {

    static OWLOntology root_ontology;
    static String root_ontology_iri;
    static OWLOntologyManager manager = OWLManager.createOWLOntologyManager();
    static String iri_onto;
    static OWLOntology normalisedOntology;
    static Set<OWLAxiom> normalisedAxioms;
    //	static String outputFileName = "RandomSignaturesTestResults.txt";

    protected static boolean timeout = false;
    static long timeoutSecs = 32400;//9h
    TimerTask task = new TimerTask(){
        public void run(){
            if( timeout ){
                System.out.println( "TIMEOUT!!" );
                System.exit( 0 );
            }
        }
    };

    static int nIterations = 3;
    static int nThreads = 16;
    static boolean removeABox = false;

    static String folder;


    public static void main(String[] args){

        if (args.length == 0) System.exit(0);

        folder = args[0];


        args = new String[]{
                   // folder + "/00001_normalised4PrisM.owl",
                   // folder + "/00024_normalised4PrisM.owl",
					folder + "/00347_normalised4PrisM.owl"//,
                   // folder + "/00354_normalised4PrisM.owl",
					//folder + "/00350_normalised4PrisM.owl",
                    //folder + "/00351_normalised4PrisM.owl",
					//folder + "/00463_normalised4PrisM.owl",
					//folder + "/00471_normalised4PrisM.owl",
					//folder + "/00477_normalised4PrisM.owl",
					//folder + "/00545_normalised4PrisM.owl",
					//folder + "/00775_normalised4PrisM.owl"
        };


        for(int i = 0; i<args.length; i++) {
            System.out.println("\n\n\nOntology: " + args[i] + "\n\n\n" );
            iri_onto = args[i];
            loadOntology();

//		for (OWLAxiom ax : normalisedAxioms)
//			System.out.println(ax.toString());


			/*
			if (args.length > 1) {
				int to = Integer.parseInt(args[1]);
				if (to > 0)
					timeoutSecs = to;
				Utility_PrisM.logInfo("timeout of " + timeoutSecs + "s is active? " + timeout);
			}
			if (args.length > 2) {
				nIterations = Integer.parseInt(args[2]);
				Utility_PrisM.logInfo(nIterations + " iterations");
			}
			if (args.length > 3) {
				nThreads = Integer.parseInt(args[3]);
				Utility_PrisM.logInfo(nThreads + " threads");
			}


			ExecutorService executor = Executors.newFixedThreadPool(1);
			Future<?> future = executor.submit(new Runnable() {
				public void run() {
					try {
						long t = System.currentTimeMillis();
						new GenuineSignaturesTest().run();
						t = System.currentTimeMillis() - t;
						System.out.println(t + " ms");

					} catch (Exception e) {
						throw new RuntimeException(e);
					}
				}
			});
			if (timeout) {
				//check the outcome of the executor thread and limit the time allowed for it to complete
				try {
					future.get(timeoutSecs, TimeUnit.SECONDS);
					future.cancel(true);
					executor.shutdown();
				} catch (TimeoutException e) {
					System.out.println("Time out! Process was taking longer than " + timeoutSecs + "s");
					//interrupts the worker thread if necessary
					future.cancel(true);
					executor.shutdown();
					System.exit(0);
				} catch (Exception e) {
					e.printStackTrace();
				}
			} else {
				//check the outcome of the executor thread and without limiting the time allowed for it to complete
				try {
					future.get();
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
			*/


            try {
                new PrismGenuineSignatures().run();
            } catch (FileNotFoundException | OWLOntologyCreationException
                    | JRDFStoreException e) {
                e.printStackTrace();
            }

        }

        System.exit(0);
    }


    public void run() throws JRDFStoreException, FileNotFoundException, OWLOntologyCreationException{

        BOT_OWLAPI_S = 0; ConceptClassification_S = 0; STAR_OWLAPI_S = 0; MODEL_INSEPARABILITY_S = 0; QUERY_INSEPARABILITY_S = 0; FACT_INSEPARABILITY_S = 0; ConceptImplication_S = 0;
        BOT_OWLAPI_T = 0; ConceptClassification_T = 0; STAR_OWLAPI_T = 0; MODEL_INSEPARABILITY_T = 0; QUERY_INSEPARABILITY_T = 0; FACT_INSEPARABILITY_T = 0; ConceptImplication_T = 0;


        System.out.println("# " + normalisedAxioms.size() + "normalised axioms");
        int sigSize = getClassesAndObjectsInSignature(normalisedOntology.getSignature()).size();
        System.out.println("# " + sigSize + "predicates in normalised ontology");

        System.out.println("signatureSize \t "
                + "BottomOWLAPI \t \t "
                + "ConceptClassification \t \t "
                + "StarOWLAPI \t \t "
                + "MODEL_INSEPARABILITY \t \t "
                + "QUERY_INSEPARABILITY \t \t "
                //+ "WeakCQ \t \t "
                + "FACT_INSEPARABILITY \t \t "
                + "ConceptImplication");
        System.out.println("signatureSize \t "
                + "size \t time \t "
                + "size \t time \t "
                + "size \t time \t "
                + "size \t time \t "
                + "size \t time \t "
                //+ "size \t time \t "
                + "size \t time \t "
                + "size \t time");


        Set<OWLAxiom> axioms = new HashSet<OWLAxiom>();
        for (OWLAxiom ax : normalisedAxioms)
            if (getClassesAndObjectsInSignature(ax.getSignature()).size() > 1)
                axioms.add(ax);
        if (axioms.size() > nIterations){
            OWLAxiom[] axiomsIndexing = indexAxioms(axioms);
            axioms.clear();
            Random r = new Random();
            int counter = 0;
            while (counter < nIterations){
                int i = r.nextInt(axiomsIndexing.length);
                OWLAxiom ax = axiomsIndexing[i];
                if (ax != null){
                    if (getClassesAndObjectsInSignature(ax.getSignature()).size() < 2){
                        axiomsIndexing[i] = null;
                    }
                    else{
                        axioms.add(ax);
                        axiomsIndexing[i] = null;
                        counter++;
                    }
                }
            }
        }

        System.out.println("# " + axioms.size() + " axioms selected out of " + normalisedAxioms.size());

        //and then we run the thing on the axioms that we have selected
        int counter = 0;
        for (OWLAxiom ax : axioms){
            System.out.println("# run number "+ counter++);
            System.out.println("# axiom: " + ax.toString());
            for (OWLEntity e: ax.getSignature()) {
                if(e instanceof OWLObjectProperty) System.out.println("Property:" + e.getIRI());
                if(e instanceof OWLClass && (!((OWLClass) e).isOWLThing()) && (!((OWLClass) e).isOWLNothing())) System.out.println("Class:" + e.getIRI());
            }

            extractModulesForSignature(//getClassesAndObjectsInSignature(
                    ax.getSignature()//)
            );
        }

        System.out.println( "Average:\t" + BOT_OWLAPI_S + "\t" + BOT_OWLAPI_T + "\t "
                + ConceptClassification_S + "\t" + ConceptClassification_T + "\t "

                + STAR_OWLAPI_S + "\t" + STAR_OWLAPI_T + "\t "
                + MODEL_INSEPARABILITY_S + "\t" + MODEL_INSEPARABILITY_T + "\t "
                + QUERY_INSEPARABILITY_S + "\t" + QUERY_INSEPARABILITY_T + "\t "
                //+ "size \t time \t "
                + FACT_INSEPARABILITY_S + "\t" + FACT_INSEPARABILITY_T + "\t "
                + ConceptImplication_S + "\t" + ConceptImplication_T);

        unloadOntology();
        //System.exit(0);
    }
    protected OWLAxiom[] indexAxioms(Set<OWLAxiom> axioms){
        OWLAxiom[] ret = new OWLAxiom[axioms.size()];
        int counter = 0;
        for (OWLAxiom ax : axioms)
            if (getClassesAndObjectsInSignature(ax.getSignature()).size()>1)
                ret[counter++] = ax;
        return ret;
    }

    protected Set<OWLEntity> getClassesAndObjectsInSignature(Set<OWLEntity> sig) {
        Set<OWLEntity> filteredSig = new HashSet<OWLEntity>();
        for (OWLEntity e : sig)
            if (e instanceof OWLObjectProperty ||
                    (e instanceof OWLClass && !(((OWLClass) e).isOWLThing() || ((OWLClass) e).isOWLNothing())))
                filteredSig.add(e);
        return filteredSig;
    }

    protected boolean alreadyEncountered(Set<OWLEntity> sig, Set<Set<OWLEntity>> encounteredSignatures){
        for (Set<OWLEntity> encSig : encounteredSignatures)
            if (emptyDiff(sig, encSig))
                return true;
        return false;
    }

    protected boolean emptyDiff(Set<OWLEntity> set1, Set<OWLEntity> set2){
        Set<OWLEntity> auxSet1 = new HashSet<OWLEntity>(set1);
        Set<OWLEntity> auxSet2 = new HashSet<OWLEntity>(set2);
        auxSet1.removeAll(set2);
        auxSet2.removeAll(set1);
        return (auxSet1.isEmpty() && auxSet2.isEmpty());
    }

    protected Set<OWLAxiom> logicalAxioms(Set<OWLAxiom> axioms) {
        Set<OWLAxiom> logicalAxioms = new HashSet<>();
        for (OWLAxiom axiom: axioms) {
            if (axiom.isOfType(AxiomType.TBoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.ABoxAxiomTypes) ||
                    axiom.isOfType(AxiomType.RBoxAxiomTypes)) {
                logicalAxioms.add(axiom);
            }
        }

        return logicalAxioms;
    }


    static long BOT_OWLAPI_S, ConceptClassification_S, STAR_OWLAPI_S, MODEL_INSEPARABILITY_S, QUERY_INSEPARABILITY_S, FACT_INSEPARABILITY_S, ConceptImplication_S;

    static long BOT_OWLAPI_T, ConceptClassification_T, STAR_OWLAPI_T, MODEL_INSEPARABILITY_T, QUERY_INSEPARABILITY_T, FACT_INSEPARABILITY_T, ConceptImplication_T;

    public void extractModulesForSignature(Set<OWLEntity> signature) throws JRDFStoreException, FileNotFoundException, OWLOntologyCreationException{

        long tmp, size;
        System.out.println("# " + signature.toString());

        String s = signature.size() + " \t ";

        PrisM extractor;
        Long t = System.currentTimeMillis();


        System.out.println("# BOT_OWLAPI");
        SyntacticLocalityModuleExtractor localityExtractor = new SyntacticLocalityModuleExtractor(manager, normalisedOntology, ModuleType.BOT);
        size = logicalAxioms(localityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        BOT_OWLAPI_S += size;
        BOT_OWLAPI_T += tmp;
/*
        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# ConceptClassification");
        extractor = new PrisM(normalisedOntology, InseparabilityRelation.CLASSIFICATION_INSEPARABILITY, nThreads);
        size = extractor.extract(signature).size();
        extractor.finishDisposal();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        ConceptClassification_S += size;
        ConceptClassification_T += tmp;
*/
        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# STAR_OWLAPI");
        localityExtractor = new SyntacticLocalityModuleExtractor(manager, normalisedOntology, ModuleType.STAR);
        size = logicalAxioms(localityExtractor.extract(signature)).size();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        STAR_OWLAPI_S += size;
        STAR_OWLAPI_T += tmp;
        System.out.println(s);

        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# MODEL_INSEPARABILITY");
        extractor = new PrisM(normalisedOntology, InseparabilityRelation.MODEL_INSEPARABILITY, nThreads);
        size = //0;
                extractor.extract(signature).size();
        extractor.finishDisposal();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        MODEL_INSEPARABILITY_S += size;
        MODEL_INSEPARABILITY_T += tmp;

        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# QUERY_INSEPARABILITY");
        extractor = new PrisM(normalisedOntology, InseparabilityRelation.QUERY_INSEPARABILITY, nThreads);
        size = 0;//extractor.extract(signature).size();
        //extractor.finishDisposal();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        QUERY_INSEPARABILITY_S += size;
        QUERY_INSEPARABILITY_T += tmp;

		/*
		reloadNormalisedOntology();
		System.out.println("# WeakCQ");
		extractor = new PrisM(normalisedOntology, InseparabilityRelation.WEAK_QUERY_INSEPARABILITY, nThreads);
		s = s + extractor.extract(signature).size() + " \t " + (System.currentTimeMillis() - t) + " \t ";
		extractor.finishDisposal();
		t = System.currentTimeMillis();
		*/
        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# FACT_INSEPARABILITY");
        extractor = new PrisM(normalisedOntology, InseparabilityRelation.FACT_INSEPARABILITY, nThreads);
        size = 0;//extractor.extract(signature).size();
        //extractor.finishDisposal();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        FACT_INSEPARABILITY_S += size;
        FACT_INSEPARABILITY_T += tmp;

        reloadNormalisedOntology();
        t = System.currentTimeMillis();
        System.out.println("# ConceptImplication");
        extractor = new PrisM(normalisedOntology, InseparabilityRelation.IMPLICATION_INSEPARABILITY, nThreads);
        size = 0;//extractor.extract(signature).size();
        //extractor.finishDisposal();
        tmp = (System.currentTimeMillis() - t);
        s = s + size + " \t " + tmp + " \t ";
        ConceptImplication_S += size;
        ConceptImplication_T += tmp;

        System.out.println(s);
    }


    static void loadOntology(){
        try {

            root_ontology = manager.loadOntology(IRI.create(iri_onto));
            //root_ontology = manager.loadOntologyFromOntologyDocument(new File(iri_onto));

            root_ontology_iri = manager.getOntologyDocumentIRI(root_ontology).toString().replace("<","").replace(">", "");//getOWLOntologyManager().getOntologyDocumentIRI(root_ontology).toString();

            if (removeABox){
                Set<OWLAxiom> rtBox = new HashSet<OWLAxiom>(root_ontology.getTBoxAxioms(true));
                rtBox.addAll(root_ontology.getRBoxAxioms(true));
                manager.removeOntology(root_ontology);
                root_ontology = manager.createOntology(rtBox, IRI.create(root_ontology_iri.replace(".owl", "-RTBox.owl")));
            }

            normalisedAxioms = getNormalisedAxioms(root_ontology);
            normalisedOntology = manager.createOntology(normalisedAxioms, IRI.create(root_ontology_iri.replace(".owl", "_normalised.owl")));

            System.out.println("\nLoaded ontology: " + iri_onto);

            System.out.println("\nLogicalAxioms: " + normalisedOntology.getLogicalAxiomCount());
            System.out.println("\nTBoxAxioms: " + normalisedOntology.getTBoxAxioms(true).size());
            System.out.println("\nABoxAxioms: " + normalisedOntology.getABoxAxioms(true).size());
            System.out.println("\nRBoxAxioms: " + normalisedOntology.getRBoxAxioms(true).size());
            System.out.println("\nClasses: " + normalisedOntology.getClassesInSignature().size());
            System.out.println("\nObjectProperties: " + normalisedOntology.getObjectPropertiesInSignature().size());
            System.out.println("\nDataProperties: " + normalisedOntology.getDataPropertiesInSignature().size());
            System.out.println("\nIndividuals: " + normalisedOntology.getIndividualsInSignature().size());


        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
            System.exit(0);
        }

    }


    static void reloadNormalisedOntology(){
        manager.removeOntology(normalisedOntology);
        manager = OWLManager.createOWLOntologyManager();
        try {
            normalisedOntology = manager.createOntology(normalisedAxioms, IRI.create(root_ontology_iri.replace(".owl", "_normalised_RTBox.owl")));
        } catch (OWLOntologyCreationException e) {
            e.printStackTrace();
        }
    }


    static void unloadOntology(){
        manager.removeOntology(root_ontology);
        System.out.println("Unloaded");
    }

//////////////////////////////////////////////////




    protected static Set<OWLAxiom> getNormalisedAxioms(OWLOntology o) {
        RLPlusOntology owlOntology = new RLPlusOntology();
        owlOntology.load(o, new NullaryBottom());
        owlOntology.simplify();
        Set<OWLAxiom> ret = clausifyAndTurnToAxioms(owlOntology.getTBox());
        String aboxOWLFile = owlOntology.getABoxPath();
        ret.addAll(OWLHelper.loadOntology(aboxOWLFile).getAxioms());
        return ret;
    }

    protected static Set<OWLAxiom> clausifyAndTurnToAxioms(OWLOntology ontology) {
        OWLClausification clausifier = new OWLClausification(new Configuration());
        OWLOntology filteredOntology = null;
        OWLOntologyManager manager = ontology.getOWLOntologyManager();

        try {
            filteredOntology = manager.createOntology();
        } catch (OWLOntologyCreationException var10) {
            var10.printStackTrace();
        }

        Set<OWLAxiom> ret = new HashSet();
        Iterator var5 = ontology.getImportsClosure().iterator();

        Iterator var7;
        while(var5.hasNext()) {
            OWLOntology onto = (OWLOntology)var5.next();
            var7 = onto.getAxioms().iterator();

            while(var7.hasNext()) {
                OWLAxiom axiom = (OWLAxiom)var7.next();
                if (axiom instanceof OWLTransitiveObjectPropertyAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSubPropertyChainOfAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLSameIndividualAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLDifferentIndividualsAxiom) {
                    ret.add(axiom);
                } else if (axiom instanceof OWLNegativeObjectPropertyAssertionAxiom) {
                    ret.add(axiom);
                } else if (!(axiom instanceof OWLNegativeDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyAssertionAxiom) && !(axiom instanceof OWLDataPropertyRangeAxiom)) {
                    manager.addAxiom(filteredOntology, axiom);
                }
            }
        }

        DLOntology dlOntology = (DLOntology)clausifier.preprocessAndClausify(filteredOntology, (Collection)null)[1];
        clausifier = null;
        OWLDataFactory factory = ontology.getOWLOntologyManager().getOWLDataFactory();
        var7 = dlOntology.getDLClauses().iterator();

        while(var7.hasNext()) {
            DLClause clause = (DLClause)var7.next();
            ret.add(RedundantAxiomRepairer.repair(OWLHelper.getOWLAxiom(ontology, clause), factory));
        }

        Iterator var15 = dlOntology.getPositiveFacts().iterator();

        while(var15.hasNext()) {
            Atom atom = (Atom)var15.next();
            OWLIndividualAxiom axiom;
            if ((axiom = OWLHelper.getABoxAssertion(manager.getOWLDataFactory(), atom)) != null) {
                ret.add(axiom);
            }
        }

        return ret;
    }

//////////////////////////////////////////////////




    //	public void run() throws JRDFStoreException, FileNotFoundException, OWLOntologyCreationException{
    //
    //		System.out.println("# " + normalisedAxioms.size() + "normalised axioms");
    //		System.out.println("# " + getClassesAndObjectsInSignature(normalisedOntology.getSignature()).size() + "predicates in normalised ontology");
    //
    //		System.out.println("signatureSize \t \t BottomOWLAPI \t \t StarOWLAPI \t \t Bottom \t \t Star \t \t CQ \t \t DisjDat \t \t ConceptImp \t \t ConceptClassif");
    //		System.out.println("signatureSize \t size \t time \t size \t time \t size \t time \t size \t time \t size \t time \t size \t time \t size \t time \t size \t time");
    //
    //		Long t = System.currentTimeMillis();
    //
    //		Set<Set<OWLEntity>> signaturesAlreadyEncountered = new HashSet<Set<OWLEntity>>();
    //		Set<OWLEntity> entitiesAlreadyEncountered = new HashSet<OWLEntity>();
    //
    //
    ////		Set<OWLEntity> sig = new HashSet<OWLEntity>();
    ////		for (OWLEntity e : normalisedOntology.getSignature())
    ////			if (e.toString().equals("<http://www.opengis.net/ont/gml#ArcByCenterPoint>") || e.toString().equals("<http://www.opengis.net/ont/gml#CircleByCenterPoint>") )
    ////				sig.add(e);
    ////		extractModulesForSignature(sig);
    //
    //		int counter = 0;
    ////		int counterSaved = 0;
    //		for (OWLAxiom ax : normalisedAxioms){
    //			Set<OWLEntity> sig = getClassesAndObjectsInSignature(ax.getSignature());
    //			boolean runForSig = true;
    //			if (entitiesAlreadyEncountered.addAll(sig)){
    ////				counterSaved++;
    ////				if (counterSaved % 100 == 0)
    ////					System.out.println(counterSaved + "full containment tests saved");
    //				signaturesAlreadyEncountered.add(sig);
    //			}
    //			else if (!alreadyEncountered(sig, signaturesAlreadyEncountered)){
    //				signaturesAlreadyEncountered.add(sig);
    //			}
    //			else
    //				runForSig = false;
    //
    //			counter++;
    //			if (counter % 100 == 0)
    //				System.out.println(counter + "/" + normalisedAxioms.size());
    //
    //			if (runForSig){
    //				System.out.println(counter);
    //				extractModulesForSignature(sig);
    //			}
    //		}
    //
    //		System.out.println(signaturesAlreadyEncountered.size() + " distinct signatures emcountered ");
    //		System.out.println(System.currentTimeMillis() - t + "ms");
    //
    //		unloadOntology();
    //		System.exit(0);
    //	}

}






