package de.uni_passau.fim.se2.se.test_prioritisation.parent_selection;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.APLC;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/07_tournament.md
class TournamentSelectionTest {

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    private static TestOrder order(final int... positions) {
        return new TestOrder(mutation(), positions);
    }

    /**
     * 3 tests x 4 lines (line 3 uncovered), see APLCTest: the APLC of the orders used below is
     * [0,1,2] = 0.5, [1,0,2] = [0,2,1] = 11/18 (about 0.611), [2,1,0] = [1,2,0] = 13/18 (about 0.722).
     */
    private static APLC aplc() {
        return new APLC(new boolean[][]{
                {true, false, false, false},
                {true, true, false, false},
                {false, true, true, false}
        });
    }

    /**
     * Population P0..P4 with the fitness values 0.5, 0.611, 0.722, 0.611, 0.722.
     */
    private static List<TestOrder> population() {
        return new ArrayList<>(List.of(
                order(0, 1, 2),
                order(1, 0, 2),
                order(2, 1, 0),
                order(0, 2, 1),
                order(1, 2, 0)));
    }

    /**
     * The global source of randomness cannot be restored exactly, so it is re-seeded with a fresh value
     * after every test to not leak a fixed seed into other tests.
     */
    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- scripted tournaments ----------

    /**
     * Size 3, population 5, all draws 0. indices = [0,1,2,3,4].
     * i=0: nextInt(5)=0 -> pick 0 -> P0 (0.5). i=1: nextInt(4)=0 -> pick 1 -> P1 (0.611) better.
     * i=2: nextInt(3)=0 -> pick 2 -> P2 (0.722) better. Winner P2.
     */
    @Test
    void bestParticipantWins() {
        final Random random = mock(Random.class);
        when(random.nextInt(5)).thenReturn(0);
        when(random.nextInt(4)).thenReturn(0);
        when(random.nextInt(3)).thenReturn(0);
        final List<TestOrder> population = population();

        final TestOrder winner = new TournamentSelection(3, aplc(), random).selectParent(population);

        assertSame(population.get(2), winner);
        verify(random).nextInt(5);
        verify(random).nextInt(4);
        verify(random).nextInt(3);
        verifyNoMoreInteractions(random);
    }

    /**
     * Size 3, population 5. Draws: nextInt(5)=4, nextInt(4)=3, nextInt(3)=0. indices = [0,1,2,3,4].
     * i=0: pick = 0+4 = 4, drawn = 4, indices -> [4,1,2,3,0]; candidate P4 (0.722).
     * i=1: pick = 1+3 = 4, drawn = indices[4] = 0, indices -> [4,0,2,3,1]; candidate P0 (0.5), worse.
     * i=2: pick = 2+0 = 2, drawn = 2; candidate P2 (0.722), equal to P4, not strictly better.
     * Tie: the earliest drawn participant P4 wins.
     */
    @Test
    void tieIsWonByTheEarliestDrawnParticipant() {
        final Random random = mock(Random.class);
        when(random.nextInt(5)).thenReturn(4);
        when(random.nextInt(4)).thenReturn(3);
        when(random.nextInt(3)).thenReturn(0);
        final List<TestOrder> population = population();

        final TestOrder winner = new TournamentSelection(3, aplc(), random).selectParent(population);

        assertSame(population.get(4), winner);
        assertNotSame(population.get(2), winner);
    }

    /**
     * Draws without replacement: population [P0 (0.5), P1 (0.611), P2 (0.722)], size 3, every draw 0.
     * i=0: nextInt(3)=0 -> P0. i=1: nextInt(2)=0 -> pick 1 -> P1. i=2: nextInt(1)=0 -> pick 2 -> P2.
     * All three take part, so P2 wins (drawing index 0 three times with replacement would return P0).
     */
    @Test
    void participantsAreDrawnWithoutReplacement() {
        final Random random = mock(Random.class);
        final List<TestOrder> population = new ArrayList<>(List.of(order(0, 1, 2), order(1, 0, 2), order(2, 1, 0)));

        final TestOrder winner = new TournamentSelection(3, aplc(), random).selectParent(population);

        assertSame(population.get(2), winner);
        verify(random).nextInt(3);
        verify(random).nextInt(2);
        verify(random).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    /**
     * Size 1: only nextInt(5)=3 is drawn, P3 (0.611) is the winner although P2 is better.
     */
    @Test
    void tournamentOfSizeOneReturnsTheDrawnParticipant() {
        final Random random = mock(Random.class);
        when(random.nextInt(5)).thenReturn(3);
        final List<TestOrder> population = population();

        final TestOrder winner = new TournamentSelection(1, aplc(), random).selectParent(population);

        assertSame(population.get(3), winner);
        verify(random).nextInt(5);
        verifyNoMoreInteractions(random);
    }

    /**
     * Size = population size = 5, all draws 0: indices stay [0,1,2,3,4]; the participants are P0..P4 in this order.
     * Fitness 0.5, 0.611 (better), 0.722 (better), 0.611, 0.722 (equal, not better) -> winner P2.
     */
    @Test
    void tournamentAsLargeAsThePopulationFindsTheFirstBest() {
        final Random random = mock(Random.class);
        final List<TestOrder> population = population();

        final TestOrder winner = new TournamentSelection(5, aplc(), random).selectParent(population);

        assertSame(population.get(2), winner);
        verify(random).nextInt(5);
        verify(random).nextInt(4);
        verify(random).nextInt(3);
        verify(random).nextInt(2);
        verify(random).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    /**
     * Size 10 > population size 3 is clamped to 3: the draws are nextInt(3), nextInt(2), nextInt(1)
     * and the best of the three participants (P2) wins.
     */
    @Test
    void tournamentLargerThanThePopulationIsClamped() {
        final Random random = mock(Random.class);
        final List<TestOrder> population = new ArrayList<>(List.of(order(0, 1, 2), order(1, 0, 2), order(2, 1, 0)));

        final TestOrder winner = new TournamentSelection(10, aplc(), random).selectParent(population);

        assertSame(population.get(2), winner);
        verify(random).nextInt(3);
        verify(random).nextInt(2);
        verify(random).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    /**
     * Default size 5, population of 8: P0..P4 have fitness 0.5, P5..P7 have 0.722. All draws 0, so the
     * participants are P0..P4 (bounds 8, 7, 6, 5, 4) and all tie: P0 wins. Had the tournament been larger,
     * P5 would have been drawn (bound 3) and would have won.
     */
    @Test
    void defaultTournamentSizeIsFive() {
        final Random random = mock(Random.class);
        final List<TestOrder> population = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            population.add(order(0, 1, 2));
        }
        for (int i = 0; i < 3; i++) {
            population.add(order(2, 1, 0));
        }

        final TestOrder winner = new TournamentSelection(aplc(), random).selectParent(population);

        assertSame(population.get(0), winner);
        verify(random).nextInt(8);
        verify(random).nextInt(7);
        verify(random).nextInt(6);
        verify(random).nextInt(5);
        verify(random).nextInt(4);
        verifyNoMoreInteractions(random);
    }

    // ---------- population ----------

    @Test
    void populationIsNotModifiedAndTheWinnerIsAnElementOfIt() {
        final Random random = mock(Random.class);
        when(random.nextInt(5)).thenReturn(4);
        when(random.nextInt(4)).thenReturn(2);
        final List<TestOrder> population = population();
        final List<TestOrder> before = new ArrayList<>(population);

        final TestOrder winner = new TournamentSelection(2, aplc(), random).selectParent(population);

        assertEquals(before.size(), population.size());
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), population.get(i));
        }
        assertTrue(population.stream().anyMatch(candidate -> candidate == winner));
        assertArrayEquals(new int[]{0, 1, 2}, population.get(0).getPositions());
        assertArrayEquals(new int[]{2, 1, 0}, population.get(2).getPositions());
    }

    @Test
    void populationOfSizeOneReturnsItsOnlyElement() {
        final Random random = mock(Random.class);
        final TestOrder only = order(1, 0, 2);

        final TestOrder winner = new TournamentSelection(5, aplc(), random).selectParent(List.of(only));

        assertSame(only, winner);
        verify(random).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    // ---------- argument checks ----------

    @Test
    void nullArgumentsOfTheConstructorsThrowNullPointerException() {
        final Random random = mock(Random.class);
        final APLC aplc = aplc();
        assertThrows(NullPointerException.class, () -> new TournamentSelection(3, null, random));
        assertThrows(NullPointerException.class, () -> new TournamentSelection(3, aplc, null));
        assertThrows(NullPointerException.class, () -> new TournamentSelection(null, random));
        assertThrows(NullPointerException.class, () -> new TournamentSelection(aplc, null));
    }

    @Test
    void invalidTournamentSizeThrowsIllegalArgumentException() {
        final Random random = mock(Random.class);
        final APLC aplc = aplc();
        assertThrows(IllegalArgumentException.class, () -> new TournamentSelection(0, aplc, random));
        assertThrows(IllegalArgumentException.class, () -> new TournamentSelection(-1, aplc, random));
        assertThrows(IllegalArgumentException.class,
                () -> new TournamentSelection(Integer.MIN_VALUE, aplc, random));
    }

    @Test
    void tournamentSizeOfOneIsAccepted() {
        final TournamentSelection selection = new TournamentSelection(1, aplc(), mock(Random.class));
        assertNotNull(selection.selectParent(List.of(order(0, 1, 2))));
    }

    @Test
    void nullPopulationThrowsNullPointerExceptionWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TournamentSelection selection = new TournamentSelection(3, aplc(), random);
        assertThrows(NullPointerException.class, () -> selection.selectParent(null));
        verifyNoInteractions(random);
    }

    @Test
    void emptyPopulationThrowsIllegalArgumentExceptionWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TournamentSelection selection = new TournamentSelection(3, aplc(), random);
        final List<TestOrder> empty = new ArrayList<>();
        assertThrows(IllegalArgumentException.class, () -> selection.selectParent(empty));
        verifyNoInteractions(random);
    }

    // ---------- real randomness ----------

    /**
     * Tournament of size 2 on P0..P4: P0 has the strictly lowest fitness. Since the two participants are distinct,
     * P0 always meets a better one and can never win; the best ones (P2, P4) do win.
     */
    @Test
    void worstParticipantNeverWinsATournamentOfTwoAndBestOnesDo() {
        Randomness.random().setSeed(1);
        final List<TestOrder> population = population();
        final TournamentSelection selection = new TournamentSelection(2, aplc(), Randomness.random());
        final int[] wins = new int[population.size()];

        for (int i = 0; i < 1000; i++) {
            wins[population.indexOf(selection.selectParent(population))]++;
        }

        assertEquals(0, wins[0]);
        assertTrue(wins[2] > 0);
        assertTrue(wins[4] > 0);
        assertEquals(1000, wins[1] + wins[2] + wins[3] + wins[4]);
    }

    @Test
    void sameSeedGivesSameSelections() {
        final List<TestOrder> population = population();
        final TournamentSelection selection = new TournamentSelection(3, aplc(), Randomness.random());

        Randomness.random().setSeed(9);
        final List<TestOrder> first = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            first.add(selection.selectParent(population));
        }

        Randomness.random().setSeed(9);
        for (int i = 0; i < 20; i++) {
            assertSame(first.get(i), selection.selectParent(population));
        }
    }
}
