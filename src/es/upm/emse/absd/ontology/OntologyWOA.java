package es.upm.emse.absd.ontology;

import es.upm.emse.absd.ontology.actions.*;
import es.upm.emse.absd.ontology.concepts.*;
import jade.content.onto.BasicOntology;
import jade.content.onto.Ontology;
import jade.content.schema.*;
import lombok.Getter;

public class OntologyWOA extends Ontology
{
    public static final String ONTOLOGY_NAME = "WOA_Ontology";
    @Getter
    public static final Ontology instance = new OntologyWOA();

    // VOCABULARY
    public static final String WOOD = "wood";
    public static final String WOOD_AMOUNT = "amountW";

    public static final String GOLD = "gold";
    public static final String GOLD_AMOUNT = "amountG";

    public static final String STONE = "stone";
    public static final String STONE_AMOUNT= "amountS";

    public static final String NEW_PHASE = "phase";
    public static final String PHASE_STEP = "phase";

    public static final String STORAGE_CAPACITY = "storageCapacity";
    public static final String STORAGE_SIZE = "size";

    public static final String REGISTER = "register";

    public static final String CHANGE_PHASE = "change";
    public static final String INFORM_INITIAL_PHASE = "initial";

    public static final String COORDINATE = "coordinate";
    public static final String COORDINATE_X = "xValue";
    public static final String COORDINATE_Y = "yValue";

    public static final String ASSIGN_NEW_UNIT = "assignNewUnit";
    public static final String UNIT_ID = "unitID";

    public static final String ALLOCATE_UNIT = "allocateUnit";
    public static final String INITIAL_POSITION = "initialPosition";

    public static final String DISTRIBUTE_MAP = "distributeMap";
    public static final String MAP_SIZE = "mapSize";

    public static final String CELL = "cell";
    public static final String COORD = "coord";
    public static final String CONTENT = "content";

    public static final String DIRECTION = "direction";
    public static final String DIR = "dir";

    public static final String DESTINATION = "destination";
    public static final String NEW_DEST = "newDest";

    public static final String MOVE = "move";
    public static final String DEST = "dest";

    public static final String REVEAL_CELL = "revealCell";
    public static final String CELL_CONTENT = "cellContent";

    public static final String COLLECT_RESOURCE = "collectResource";

    public static final String BUILDING = "building";
    public static final String TYPE = "type";

    public static final String CONSTRUCT_BUILDING = "constructBuilding";

    public static final String CREATE_UNIT = "createUnit";

    public static final String INFORM_NEW_BUILDING = "informNewBuilding";

    public static final String INFORM_TRIBE_RESOURCES = "informTribeResources";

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

            ConceptSchema coordinateSchema = new ConceptSchema(COORDINATE);
            add(coordinateSchema, Coordinate.class);

            ConceptSchema directionSchema = new ConceptSchema(DIRECTION);
            add(directionSchema, Direction.class);

            ConceptSchema destinationSchema = new ConceptSchema(DESTINATION);
            add(destinationSchema, Destination.class);

            ConceptSchema cellSchema = new ConceptSchema(CELL);
            add(cellSchema, Cell.class);

            ConceptSchema buildingSchema = new ConceptSchema(BUILDING);
            add(buildingSchema, Building.class);

            // adding AgentAction(s)
            AgentActionSchema registerSchema = new AgentActionSchema(REGISTER);
            add(registerSchema, Register.class);

            AgentActionSchema informInitialResourcesSchema = new AgentActionSchema(INFORM_INITIAL_PHASE);
            add(informInitialResourcesSchema, InformInitialResources.class);

            AgentActionSchema changePhaseSchema = new AgentActionSchema(CHANGE_PHASE);
            add(changePhaseSchema, ChangePhase.class);

            AgentActionSchema assignNewUnitSchema = new AgentActionSchema(ASSIGN_NEW_UNIT);
            add(assignNewUnitSchema, AssignNewUnit.class);

            AgentActionSchema allocateUnitSchema = new AgentActionSchema(ALLOCATE_UNIT);
            add(allocateUnitSchema, AllocateUnit.class);

            AgentActionSchema distributeMapSchema = new AgentActionSchema(DISTRIBUTE_MAP);
            add(distributeMapSchema, DistributeMap.class);

            AgentActionSchema moveSchema = new AgentActionSchema(MOVE);
            add(moveSchema, Move.class);

            AgentActionSchema collectResourceSchema = new AgentActionSchema(COLLECT_RESOURCE);
            add(collectResourceSchema, CollectResource.class);

            AgentActionSchema revealCellSchema = new AgentActionSchema(REVEAL_CELL);
            add(revealCellSchema, RevealCell.class);

            AgentActionSchema constructBuildingSchema = new AgentActionSchema(CONSTRUCT_BUILDING);
            add(constructBuildingSchema, ConstructBuilding.class);

            AgentActionSchema createUnitSchema = new AgentActionSchema(CREATE_UNIT);
            add(createUnitSchema, CreateUnit.class);

            AgentActionSchema informNewBuildingSchema = new AgentActionSchema(INFORM_NEW_BUILDING);
            add(informNewBuildingSchema, InformNewBuilding.class);

            AgentActionSchema informTribeResourcesSchema = new AgentActionSchema(INFORM_TRIBE_RESOURCES);
            add(informTribeResourcesSchema, InformTribeResources.class);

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

            coordinateSchema.add(COORDINATE_X, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);
            coordinateSchema.add(COORDINATE_Y, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

            assignNewUnitSchema.add(UNIT_ID, (TermSchema) getSchema(BasicOntology.AID), ObjectSchema.MANDATORY);

            allocateUnitSchema.add(INITIAL_POSITION, coordinateSchema, ObjectSchema.MANDATORY);

            distributeMapSchema.add(MAP_SIZE, coordinateSchema, ObjectSchema.MANDATORY);

            directionSchema.add(DIR, (TermSchema) getSchema(BasicOntology.INTEGER), ObjectSchema.MANDATORY);

            destinationSchema.add(NEW_DEST, coordinateSchema, ObjectSchema.MANDATORY);

            cellSchema.add(COORD, coordinateSchema, ObjectSchema.MANDATORY);
            cellSchema.add(CONTENT, (TermSchema) getSchema(BasicOntology.STRING), ObjectSchema.MANDATORY);

            moveSchema.add(DEST, directionSchema, ObjectSchema.MANDATORY);

            revealCellSchema.add(CELL_CONTENT, cellSchema, ObjectSchema.MANDATORY);

            buildingSchema.add(TYPE,(TermSchema) getSchema(BasicOntology.STRING), ObjectSchema.MANDATORY);

            constructBuildingSchema.add(BUILDING, buildingSchema, ObjectSchema.MANDATORY);

            informNewBuildingSchema.add(BUILDING, buildingSchema, ObjectSchema.MANDATORY);
            informNewBuildingSchema.add(CELL, cellSchema, ObjectSchema.MANDATORY);

            informTribeResourcesSchema.add(WOOD, woodSchema, ObjectSchema.MANDATORY);
            informTribeResourcesSchema.add(STONE, stoneSchema, ObjectSchema.MANDATORY);
            informTribeResourcesSchema.add(GOLD, goldSchema, ObjectSchema.MANDATORY);
            informTribeResourcesSchema.add(STORAGE_CAPACITY, capacitySchema, ObjectSchema.MANDATORY);
        }
        catch (java.lang.Exception e)
        {
            e.printStackTrace();
        }

    }
}
