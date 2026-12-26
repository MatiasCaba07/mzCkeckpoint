package com.mzcheckpoint.direct;

/** Camera path: position for a path fraction f (0 = start, 1 = end). Values outside 0..1 must keep going smoothly (used while two shots overlap in a morph). */
public interface PosFn {
    void at(float f, double[] out);
}
