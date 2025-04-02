package es.upm.emse.absd.ontology;

import es.upm.emse.absd.ontology.actions.InformInitialResources;
import es.upm.emse.absd.ontology.actions.Register;
import es.upm.emse.absd.ontology.actions.ChangePhase;
import es.upm.emse.absd.ontology.concepts.Gold;
import es.upm.emse.absd.ontology.concepts.NewPhase;
import es.upm.emse.absd.ontology.concepts.Wood;
import es.upm.emse.absd.ontology.concepts.Stone;
import es.upm.emse.absd.ontology.concepts.StorageCapacity;
import jade.content.onto.BasicOntology;
import jade.content.onto.Ontology;
import jade.content.schema.*;
import lombok.Getter;

public class OntologyWOA extends Ontology
{
    public static final String ONTOLOGY_NAME = "WOA_Ontology";
    @Getter
    private static final Ontology instance = new OntologyWOA();

    // VOCABULARY
    public static final String WOOD = "wood";
    public static final String WOOD_AMOUNT = "amountW";

    public static final String GOLD = "gold";
    public static final String GOLD_AMOUNT = "amountG";

    public static final String STONE = "stone";
    public static final String STONE_AMOUNT= "amountS";

    public static final String NEW_PHASE = "phase";
    public static final String PHASE_STEP = "phase";

    public static final String STORAGE_CAPACITY = "capacity";
    public static final String STORAGE_SIZE = "size";

    public static final String REGISTER = "register";

    public static final String CHANGE_PHASE = "change";
    public static final String INFORM_INITIAL_PHASE = "initial";

    private OntologyWOA() {
        super(ONTOLOGY_NAME, BasicOntology.getInstance());
        try
        {
            // adding Concept(s)
            ConceptSchema woodSchema = new ConceptSchema(WOOD);
            add(woodSchema, Wood.class);

            ConceptSchema stoneSchema = new ConceptSchema(STONE);
            add(stoneSchema, Stone.class);

            ConceptSchema goldSchema = new ConceptSchema(GOLD);
            add(goldSchema, Gold.class);

            ConceptSchema phaseSchema = new ConceptSchema(NEW_PHASE);
            add(phaseSchema, NewPhase.class);

            ConceptSchema capacitySchema = new ConceptSchema(STORAGE_CAPACITY);
            add(capacitySchema, StorageCapacity.class);

            // adding AgentAction(s)
            AgentActionSchema registerSchema = new AgentActionSchema(REGISTER);
            add(registerSchema, Register.class);

            AgentActionSchema informInitialResourcesSchema = new AgentActionSchema(INFORM_INITIAL_PHASE);
            // TODO check if this is correct
            add(informInitialResourcesSchema, InformInitialResources.class);

            AgentActionSchema changePhaseSchema = new AgentActionSchema(CHANGE_PHASE);
            add(changePhaseSchema, ChangePhase.class);

            // adding fields
            woodSchema.add(WOOD_AMOUNT, (TermSchema)getSchema(BasicOntology.FLOAT), ObjectSchema.MANDATORY);
            goldSchema.add(GOLD_AMOUNT, (TermSchema)getSchema(BasicOntology.FLOAT), ObjectSchema.MANDATORY);
            stoneSchema.add(STONE_AMOUNT, (TermSchema)getSchema(BasicOntology.FLOAT), ObjectSchema.MANDATORY);
            phaseSchema.add(PHASE_STEP, (TermSchema)getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
            capacitySchema.add(STORAGE_SIZE, (TermSchema)getSchema(BasicOntology.FLOAT), ObjectSchema.MANDATORY);

            informInitialResourcesSchema.add(WOOD, woodSchema, ObjectSchema.MANDATORY);
            informInitialResourcesSchema.add(STONE, stoneSchema, ObjectSchema.MANDATORY);
            informInitialResourcesSchema.add(GOLD, goldSchema, ObjectSchema.MANDATORY);
            informInitialResourcesSchema.add(STORAGE_CAPACITY, capacitySchema, ObjectSchema.MANDATORY);
        }
        catch (java.lang.Exception e)
        {
            e.printStackTrace();
        }

    }
}
