package com.bobrust.generator;

import com.bobrust.util.data.AppConstants;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

class HillClimbGenerator {
	// Number of top candidates to hill-climb in parallel (one per CPU core).
	private static final int PARALLEL_CLIMBERS = Math.max(1, Runtime.getRuntime().availableProcessors());

	private static void evaluateRandomStates(List<State> random_states) {
		final int len = random_states.size();
		for (int i = 0; i < len; i++) {
			State state = random_states.get(i);
			state.score = -1;
			state.shape.randomize();
		}
		random_states.parallelStream().forEach(State::getEnergy);
	}

	public static State getHillClimb(State state, int maxAge) {
		float minimumEnergy = state.getEnergy();

		// Prevent infinite recursion
		int maxLoops = 4096;

		State undo = state.getCopy();

		// This function will minimize the energy of the input state
		for (int i = 0; i < maxAge && (maxLoops-- > 0); i++) {
			state.doMove(undo);
			float energy = state.getEnergy();

			if (energy >= minimumEnergy) {
				state.fromValues(undo);
			} else {
				minimumEnergy = energy;
				i = -1;
			}
		}

		if (maxLoops <= 0 && AppConstants.DEBUG_GENERATOR) {
			AppConstants.LOGGER.warn("HillClimbGenerator failed to find a better shape after {} tries", 4096);
		}

		return state;
	}

	public static State getBestHillClimbState(List<State> random_states, int age, int times) {
		// Step 1: evaluate all random states in parallel (unchanged behaviour).
		evaluateRandomStates(random_states);

		// Step 2: pick the top-K candidates (K = CPU cores) and hill-climb them
		// all in parallel.  Each candidate is an independent copy so there is no
		// shared mutable state between threads.
		final int K = Math.min(PARALLEL_CLIMBERS, random_states.size());
		final List<State> topK = new ArrayList<>(K);

		// Sort random_states by ascending energy (scores already computed above)
		// and make independent copies of the top-K for parallel hill climbing.
		random_states.sort(Comparator.comparingDouble(s -> s.getEnergy()));
		for (int k = 0; k < K; k++) {
			topK.add(random_states.get(k).getCopy());
		}

		// Step 3: hill-climb each candidate on its own thread.
		topK.parallelStream().forEach(s -> getHillClimb(s, age));

		// Step 4: return the best result.
		float bestEnergy = Float.MAX_VALUE;
		State bestState = topK.get(0);
		for (State s : topK) {
			float e = s.getEnergy();
			if (e < bestEnergy) {
				bestEnergy = e;
				bestState = s;
			}
		}
		return bestState;
	}
}
