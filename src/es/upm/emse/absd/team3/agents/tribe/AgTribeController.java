package es.upm.emse.absd.team3.agents.tribe;

import static es.upm.emse.absd.Utils.ANSI_CYAN;

import es.upm.emse.absd.ontology.OntologyWOA;
import es.upm.emse.absd.ontology.concepts.Building;
import es.upm.emse.absd.ontology.concepts.Cell;
import es.upm.emse.absd.team3.agents.tribe.behaviours.TribeControllerBehaviour;
import jade.content.lang.sl.SLCodec;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.java.Log;

import java.util.*;

/**
 * The AgTribeController agent is responsible for managing a single tribe’s
 * internal state (resources, known map cells, built buildings) and assigning
 * directives (e.g., BUILD, EXPLORE, EXPLOIT, MINE) to its units. Upon setup,
 * it registers the content language and launches the TribeControllerBehaviour,
 * which handles incoming messages and orchestrates tribe activities.
 */
@Log @Getter @Setter
public class AgTribeController extends Agent {

	// Current resource counts for this tribe
	private int wood = 0;
	private int gold = 0;
	private int stone = 0;
	private int storageCapacity = 0;

	// Tracks the AIDs of all known units in this tribe
	private final Set<AID> unitIDs = new HashSet<>();

	// Dimensions of the game map, once received
	private int mapWidth = -1;
	private int mapHeight = -1;

	// Set of map cells that this tribe has revealed
	private final Set<Cell> revealedCells = new HashSet<>();

	// List of buildings this tribe has constructed
	private final List<Building> knownBuildings = new ArrayList<>();

	// Mapping from each unit AID to its current assigned directive
	private final Map<AID, String> unitDirectives = new HashMap<>();

	// DIRECTIVES
	public static final String BUILD_DIRECTIVE = "BUILD";
	public static final String EXPLORE_DIRECTIVE = "EXPLORE";
	public static final String EXPLOIT_DIRECTIVE = "EXPLOIT";
	public static final String MINE_DIRECTIVE = "MINE";


	protected void setup()
	{
		log.info(ANSI_CYAN + this.getLocalName() + ": I'm alive!!!");

		getContentManager().registerLanguage(new SLCodec());
		addBehaviour(new TribeControllerBehaviour(this));
	}

	/**
	 * Decides which directive to assign to the given unit, based on the
	 * current allocation of directives among all known units.
	 *
	 * The logic is:
	 *  1. If no directives have yet been assigned to any unit, instruct to BUILD
	 *     (e.g., first unit should build a town hall).
	 *  2. Otherwise, count how many units are exploiting or mining.
	 *     If that number is <= half of the total units, assign EXPLOIT.
	 *  3. Otherwise, default to EXPLORE.
	 *
	 * @param unit the AID of the unit for which to decide a directive
	 * @return one of BUILD_DIRECTIVE, EXPLORE_DIRECTIVE, EXPLOIT_DIRECTIVE, or MINE_DIRECTIVE
	 */
	public String decideDirective(AID unit) {
		// our first unit should build a town hall and then a store
		if (unitDirectives.isEmpty()) {
			return BUILD_DIRECTIVE;
		}

		// if less than half are exploiting then exploit
		int numExploiting = 0;
		for (AID unitID : unitDirectives.keySet()) {
			if (unitDirectives.get(unitID).equals(EXPLOIT_DIRECTIVE) || unitDirectives.get(unitID).equals(MINE_DIRECTIVE)) {
				numExploiting += 1;
			}
		}

		if (numExploiting <= Math.ceil((double) unitIDs.size() / 2)) {
			return EXPLOIT_DIRECTIVE;
		}

		// Always default to explore
		return EXPLORE_DIRECTIVE;
	}

	/**
	 * Assigns a directive (BUILD, EXPLORE, EXPLOIT, or MINE) to the specified unit.
	 * This method performs two steps:
	 *  1. Records the directive in the unitDirectives map.
	 *  2. Enqueues a OneShotBehaviour that immediately sends an ACLMessage REQUEST
	 *     to the unit containing the directive. The message uses SLCodec and the
	 *     OntologyWOA.
	 *
	 * @param unit      the AID of the unit to instruct
	 * @param directive one of BUILD_DIRECTIVE, EXPLORE_DIRECTIVE, EXPLOIT_DIRECTIVE, or MINE_DIRECTIVE
	 */
	public void assignDirective(AID unit, String directive) {
		// 1) put into the map
		unitDirectives.put(unit, directive);

		// 2) enqueue a OneShotBehaviour to send the actual ACLMessage
		addBehaviour(new OneShotBehaviour(this) {
			@Override
			public void action() {
				ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
				msg.addReceiver(unit);
				msg.setLanguage(new SLCodec().getName());
				msg.setOntology(OntologyWOA.getInstance().getName());

				msg.setContent(directive);

				send(msg);

				log.info(ANSI_CYAN + getLocalName() +
						": → instructed unit " + unit.getLocalName() +
						" to [" + directive + "]");
			}
		});
	}
}
