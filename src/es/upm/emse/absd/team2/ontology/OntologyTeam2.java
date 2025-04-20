package es.upm.emse.absd.team2.ontology;

import es.upm.emse.absd.team2.ontology.actions.InformRegistration;
import es.upm.emse.absd.team2.ontology.actions.RequestUnitDimensions;
import jade.content.onto.BasicOntology;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.schema.AgentActionSchema;
import jade.content.schema.ObjectSchema;
import jade.content.schema.PrimitiveSchema;
import jade.content.schema.TermSchema;
import lombok.Getter;

public class OntologyTeam2 extends Ontology {

    public static final String ONTOLOGY_NAME = "Team2-Ontology";
    @Getter
    private static final Ontology instance = new OntologyTeam2();

    // Vocabulary
    public static final String INFORM_REGISTRATION = "InformRegistration";
    public static final String TRIBE_AID = "tribeAID";
    public static final String REQUEST_UNIT_DIMENSIONS = "RequestUnitDimensions";
    public static final String TRIBE_NAME = "tribeName";

    private OntologyTeam2() {
        // Extend the base ontology
        super(ONTOLOGY_NAME, BasicOntology.getInstance());

        try {
            // Define schema for InformRegistration
            AgentActionSchema informRegSchema = new AgentActionSchema(INFORM_REGISTRATION);
            add(informRegSchema, InformRegistration.class);

            AgentActionSchema unitDimensionSchema = new AgentActionSchema(REQUEST_UNIT_DIMENSIONS);
            add(unitDimensionSchema, RequestUnitDimensions.class);

            // Add field: tribeAID
            informRegSchema.add(
                    TRIBE_AID,
                    (TermSchema) getSchema(BasicOntology.AID),
                    ObjectSchema.MANDATORY
            );

            unitDimensionSchema.add(
                    TRIBE_NAME,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );

        } catch (OntologyException e) {
            e.printStackTrace();
        }
    }
}