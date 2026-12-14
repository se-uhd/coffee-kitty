----------------------------- MODULE Consumption -----------------------------
(***************************************************************************)
(* The coffee count of one user as CoffeeConsumptionServiceImpl implements *)
(* it: adding a coffee (FR-13), undoing it (FR-3), reporting the undo      *)
(* status (FR-9), and the correction of an admin (FR-8). For each coffee   *)
(* time that the service stores, the model keeps "recent" (within its      *)
(* grace period) or "old". Grace periods end in the order in which the     *)
(* user added the coffees. The note of a correction falls into one of the  *)
(* classes that CountCorrection accepts or refuses. MaxCount stands for    *)
(* 2,147,483,647 (Int.MAX_VALUE), the count at which the service refuses a *)
(* coffee, and MaxCorrected for 1,000,000, the largest count of a          *)
(* correction.                                                             *)
(***************************************************************************)
EXTENDS Integers, Sequences

CONSTANTS MaxCount, MaxCorrected

ASSUME MaxCorrected \in 0..MaxCount

VARIABLES count, times

vars == <<count, times>>

Recent(time) == time = "recent"
Last(seq) == seq[Len(seq)]
DropLast(seq, n) == IF n >= Len(seq) THEN <<>> ELSE SubSeq(seq, 1, Len(seq) - n)

\* The checks of CoffeeConsumptionServiceImpl.undo and CoffeeConsumptionServiceImpl.undoableUntil
CanUndo(c, t) == c > 0 /\ t # <<>> /\ Recent(Last(t))

TimesAfterAdd(t) == SelectSeq(t, Recent) \o <<"recent">>

TimesAfterCorrection(c, t, newCount) == IF newCount < c THEN DropLast(t, c - newCount) ELSE t

\* A blank note counts as no note (FR-8).
ValidNotes == {"none", "blank", "short", "longest"}

InvalidNotes == {"too long", "NUL character"}

Init == count = 0 /\ times = <<>>

AddCoffee ==
    /\ count < MaxCount
    /\ count' = count + 1
    /\ times' = TimesAfterAdd(times)

RefuseCoffee == count = MaxCount /\ UNCHANGED vars

\* CoffeeConsumptionServiceImpl.applyDelta accepts only a delta of 1 (FR-13).
RefusedDeltas == {-1, 0, 2}

RefuseDelta == \E delta \in RefusedDeltas : UNCHANGED vars

Undo ==
    /\ CanUndo(count, times)
    /\ count' = count - 1
    /\ times' = DropLast(times, 1)

\* CoffeeConsumptionServiceImpl.undoableUntil returns the end of the grace period of the most recent coffee (FR-9).
ReportUndoable == CanUndo(count, times) /\ UNCHANGED vars

\* CoffeeConsumptionServiceImpl.undoableUntil returns null when an undo fails (FR-9).
ReportNotUndoable == ~CanUndo(count, times) /\ UNCHANGED vars

Correct ==
    \E newCount \in 0..MaxCorrected, note \in ValidNotes :
        /\ count' = newCount
        /\ times' = TimesAfterCorrection(count, times, newCount)

RefuseCorrection ==
    \E newCount \in -1..(MaxCorrected + 1), note \in ValidNotes \cup InvalidNotes :
        /\ newCount < 0 \/ newCount > MaxCorrected \/ note \in InvalidNotes
        /\ UNCHANGED vars

\* A correction with an expected count other than the count (FR-8).
RefuseStaleCorrection == UNCHANGED vars

\* Only an admin corrects a coffee count (FR-8).
RefuseCorrectionByUser == UNCHANGED vars

GracePeriodEnds ==
    \E i \in 1..Len(times) :
        /\ Recent(times[i])
        /\ \A j \in 1..(i - 1) : ~Recent(times[j])
        /\ times' = [times EXCEPT ![i] = "old"]
        /\ UNCHANGED count

Next ==
    \/ AddCoffee \/ RefuseCoffee \/ RefuseDelta \/ Undo \/ ReportUndoable \/ ReportNotUndoable
    \/ Correct \/ RefuseCorrection \/ RefuseStaleCorrection \/ RefuseCorrectionByUser \/ GracePeriodEnds

Spec == Init /\ [][Next]_vars

NoMoreTimesThanCoffees == Len(times) <= count
==============================================================================
