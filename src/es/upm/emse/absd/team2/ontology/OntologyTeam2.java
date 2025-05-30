package es.upm.emse.absd.team2.ontology;

import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Coordinate;
import es.upm.emse.absd.ontology.concepts.Destination;
import es.upm.emse.absd.ontology.concepts.Direction;
import es.upm.emse.absd.team2.ontology.actions.*;
import jade.content.onto.BasicOntology;
import jade.content.onto.Ontology;
import jade.content.onto.OntologyException;
import jade.content.schema.*;
import lombok.Getter;
import lombok.Setter;

public class OntologyTeam2 extends Ontology {

    public static final String ONTOLOGY_NAME = "Team2-Ontology";
    @Getter
    private static final Ontology instance = new OntologyTeam2();

    // Vocabulary
    public static final String INFORM_REGISTRATION = "InformRegistration";
    public static final String TRIBE_AID = "tribeAID";

    public static final String MOVE_UNIT = "MoveUnit";
    public static final String UNIT_ID = "unitId";
    public static final String DIRECTION = "direction";
    public static final String DIR = "dir";

    public static final String DESTINATION = "destination";
    public static final String NEW_DEST = "newDest";

    public static final String BUILDING = "building";
    public static final String TYPE = "type";

    public static final String REQUEST_BUILDING = "RequestBuilding";

    public static final String REQUEST_UNIT_DIMENSIONS = "RequestUnitDimensions";
    public static final String TRIBE_NAME = "tribeName";
    public static final String RESOURCE_REQUEST = "ResourceRequest";
    public static final String POSITION = "position";
    @Getter @Setter
    public static final String UNIT = "unit";

    @Getter @Setter
    public static final String COORDINATE = "coordinate";
    public static final String COORDINATE_X = "xValue";
    public static final String COORDINATE_Y = "yValue";

    public static final String TRIBE_LOCATION = "TribeLocation";

    public static final String INFORM_CONSTRUCTION_COMPLETE = "InformConstructionComplete";
    public static final String TRIBE_NUMBER = "tribeNumber";
    public static final String BUILDING_TYPE = "buildingType";

    public static final String TOWN_HALL_REQUEST = "TownHallRequest";

    public static final String REQUEST_TRIBE_RESOURCE_AMOUNT = "RequestTribeResourceAmount";

    private OntologyTeam2() {
        // Extend the base ontology
        super(ONTOLOGY_NAME, BasicOntology.getInstance());

        try {
            // Define schema for InformRegistration
            AgentActionSchema informRegSchema = new AgentActionSchema(INFORM_REGISTRATION);
            add(informRegSchema, InformRegistration.class);

            // Add field: tribeAID
            informRegSchema.add(
                    TRIBE_AID,
                    (TermSchema) getSchema(BasicOntology.AID),
                    ObjectSchema.MANDATORY
            );






            // Define schema for RequestUnitDimensions
            AgentActionSchema unitDimensionSchema = new AgentActionSchema(REQUEST_UNIT_DIMENSIONS);
            add(unitDimensionSchema, RequestUnitDimensions.class);


            unitDimensionSchema.add(
                    TRIBE_NAME,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );

            // Resource Request
            AgentActionSchema resourceRequestSchema = new AgentActionSchema(RESOURCE_REQUEST);
            add(resourceRequestSchema, ResourceRequest.class);

            // Resource Request: Add position
            ConceptSchema coordinateSchema = new ConceptSchema(COORDINATE);
            add(coordinateSchema, Coordinate.class);
            coordinateSchema.add(COORDINATE_X, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
            coordinateSchema.add(COORDINATE_Y, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
            resourceRequestSchema.add(POSITION, coordinateSchema, ObjectSchema.MANDATORY);


            // Town Hall Request
            AgentActionSchema townHallRequestSchema = new AgentActionSchema(TOWN_HALL_REQUEST);
            add(townHallRequestSchema, TownHallRequest.class);

            // Town Hall Request: Add unitAID
            townHallRequestSchema.add(
                    UNIT,
                    (TermSchema) getSchema(BasicOntology.AID),
                    ObjectSchema.MANDATORY
            );

            townHallRequestSchema.add(
                    POSITION,
                    coordinateSchema,
                    ObjectSchema.MANDATORY
            );

            townHallRequestSchema.add(
                    TRIBE_NAME,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );

            // Direction
            ConceptSchema directionSchema = new ConceptSchema(DIRECTION);
            add(directionSchema, Direction.class);

            directionSchema.add(DIR, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

            ConceptSchema destinationSchema = new ConceptSchema(DESTINATION);
            add(destinationSchema, Destination.class);

            destinationSchema.add(NEW_DEST, coordinateSchema, ObjectSchema.MANDATORY);

            // Define schema for MoveUnit
            AgentActionSchema moveUnitSchema = new AgentActionSchema(MOVE_UNIT);
            add(moveUnitSchema, MoveUnit.class);

            // Add fields: unitId and direction
            moveUnitSchema.add(
                    UNIT_ID,
                    (TermSchema) getSchema(BasicOntology.AID),
                    ObjectSchema.MANDATORY
            );
            moveUnitSchema.add(
                    POSITION,
                    coordinateSchema,
                    ObjectSchema.MANDATORY
            );
            moveUnitSchema.add(
                    DIRECTION,
                    directionSchema,
                    ObjectSchema.MANDATORY
            );

            // Construct Building Action
            ConceptSchema buildingSchema = new ConceptSchema(BUILDING);
            add(buildingSchema, Building.class);
            buildingSchema.add(TYPE,(TermSchema) getSchema(BasicOntology.STRING), ObjectSchema.MANDATORY);

            ConceptSchema constructBuildingSchema = new ConceptSchema(REQUEST_BUILDING);
            add(constructBuildingSchema, RequestBuilding.class);
            constructBuildingSchema.add(BUILDING, buildingSchema, ObjectSchema.MANDATORY);
            constructBuildingSchema.add(POSITION, coordinateSchema, ObjectSchema.MANDATORY);
            constructBuildingSchema.add(UNIT_ID, (TermSchema) getSchema(BasicOntology.STRING), ObjectSchema.OPTIONAL);

            // Resource Request: Add unitAID

            resourceRequestSchema.add(
                    UNIT,
                    (TermSchema) getSchema(BasicOntology.AID),
                    ObjectSchema.MANDATORY
            );

            //TribeLocation
            AgentActionSchema tribeLocationSchema = new AgentActionSchema(TRIBE_LOCATION);
            add(tribeLocationSchema, TribeLocation.class);

            tribeLocationSchema.add(
                    TRIBE_NAME,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );

            tribeLocationSchema.add(
                    POSITION, coordinateSchema, ObjectSchema.MANDATORY
            );

            // Inform Construction Complete
            AgentActionSchema informConstructionCompleteSchema = new AgentActionSchema(INFORM_CONSTRUCTION_COMPLETE);
            add(informConstructionCompleteSchema, InformConstructionComplete.class);
            informConstructionCompleteSchema.add(
                    TRIBE_NUMBER,
                    (TermSchema) getSchema(BasicOntology.INTEGER),
                    ObjectSchema.MANDATORY
            );
            informConstructionCompleteSchema.add(
                    BUILDING_TYPE,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );


            //Tribe Resource Amount Request
            AgentActionSchema requestTribeResourceAmountSchema = new AgentActionSchema(REQUEST_TRIBE_RESOURCE_AMOUNT);
            add(requestTribeResourceAmountSchema, RequestTribeResourceAmount.class);

            requestTribeResourceAmountSchema.add(
                    TRIBE_NAME,
                    (TermSchema) getSchema(BasicOntology.STRING),
                    ObjectSchema.MANDATORY
            );

        } catch (OntologyException e) {
            e.printStackTrace();
        }
    }
}