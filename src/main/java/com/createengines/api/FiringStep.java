package com.createengines.api;

/**
 * One firing in an engine's cycle, as {@link EngineApi#firingOrder} lists them: enough to draw the firing order, the engine
 * it belongs to and when in the cycle each cylinder goes off. <b>Frozen</b> at API 2.0 (see {@link ApiVersion}).
 *
 * @param angle     crank degrees into the engine's 720 degree cycle at which it fires, from 0 up to 720
 * @param cylinder  the cylinder's number, from 1: cylinders are counted along the first crank from its west or north end, then
 *                  along the next, and one with no firing (no cam, or a part missing) keeps its number. A rotor is one
 *                  cylinder and fires twice a cycle, as does a Ported Cylinder (a two-stroke), which needs no cam without one
 * @param line      which crankshaft it is on, from 1; more than 1 only where cranks are geared together into one engine
 * @param crankThrow which throw along that crankshaft it is on, from 1 at the west or north end
 * @param bank      where the cylinder sits from its throw: {@code up}, {@code down}, {@code north}, {@code south},
 *                  {@code east}, {@code west} or two of them joined, as {@code up-east} in a V; {@code rotor} for a rotor
 * @param rotor     whether it is a Wankel rotor
 * @param fired     whether it burned its charge in its last cycle; false for every one while the engine stands
 */
public record FiringStep(float angle, int cylinder, int line, int crankThrow, String bank, boolean rotor, boolean fired) {
}
