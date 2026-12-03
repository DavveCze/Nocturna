package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.network.SaveWerewolfAppearancePayload;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

/**
 * Pure client-side state machine for tracking werewolf appearance draft edits,
 * in-flight save requests, request-id correlation, and timeout handling.
 */
public final class WerewolfAppearanceSaveState {

    public enum SaveStatus {
        IDLE,
        SAVING,
        SAVED,
        REJECTED
    }

    public record SaveRequest(long requestId, PlayerWerewolfAppearance appearance) {}

    public static final int SAVE_TIMEOUT_TICKS = 100;
    public static final String REASON_TIMEOUT = "timeout";

    private static final AtomicLong NEXT_REQUEST_ID = new AtomicLong(1L);

    private final LongSupplier requestIdSupplier;

    private PlayerWerewolfAppearance confirmedAppearance;
    private PlayerWerewolfAppearance draftAppearance;
    private SaveStatus saveStatus = SaveStatus.IDLE;
    private String statusReasonCode = "";
    private int savingTicks = 0;
    private long pendingRequestId = 0L;
    private @Nullable PlayerWerewolfAppearance pendingAppearance = null;

    public WerewolfAppearanceSaveState(PlayerWerewolfAppearance initialAppearance) {
        this(initialAppearance, NEXT_REQUEST_ID::getAndIncrement);
    }

    WerewolfAppearanceSaveState(PlayerWerewolfAppearance initialAppearance, LongSupplier requestIdSupplier) {
        this.confirmedAppearance = initialAppearance;
        this.draftAppearance = initialAppearance;
        this.requestIdSupplier = requestIdSupplier;
    }

    public PlayerWerewolfAppearance confirmedAppearance() {
        return this.confirmedAppearance;
    }

    public PlayerWerewolfAppearance draftAppearance() {
        return this.draftAppearance;
    }

    public SaveStatus saveStatus() {
        return this.saveStatus;
    }

    public String statusReasonCode() {
        return this.statusReasonCode;
    }

    public boolean isSaving() {
        return this.saveStatus == SaveStatus.SAVING;
    }

    public long pendingRequestId() {
        return this.pendingRequestId;
    }

    public boolean hasUnsavedChanges() {
        return !this.draftAppearance.equals(this.confirmedAppearance);
    }

    public void setDraft(PlayerWerewolfAppearance nextDraft) {
        this.draftAppearance = nextDraft;
        if (this.saveStatus != SaveStatus.SAVING) {
            this.saveStatus = SaveStatus.IDLE;
            this.statusReasonCode = "";
        }
    }

    /**
     * Starts a save request by snapshotting the current draft and binding a unique request ID.
     *
     * @return the request to send, or empty if a save is already in progress.
     */
    public Optional<SaveRequest> beginSave() {
        if (this.saveStatus == SaveStatus.SAVING) {
            return Optional.empty();
        }
        long requestId = Math.max(1L, this.requestIdSupplier.getAsLong());
        PlayerWerewolfAppearance snapshot = this.draftAppearance;
        this.pendingRequestId = requestId;
        this.pendingAppearance = snapshot;
        this.saveStatus = SaveStatus.SAVING;
        this.statusReasonCode = "";
        this.savingTicks = 0;
        return Optional.of(new SaveRequest(requestId, snapshot));
    }

    /**
     * Applies a server save result only if it matches the currently pending request.
     *
     * @return true if the response matched the active request and updated state.
     */
    public boolean onSaveResult(long requestId, boolean accepted, @Nullable String reasonCode) {
        if (this.saveStatus != SaveStatus.SAVING
                || requestId <= 0L
                || requestId != this.pendingRequestId
                || this.pendingAppearance == null) {
            return false;
        }

        PlayerWerewolfAppearance sentAppearance = this.pendingAppearance;
        this.savingTicks = 0;
        this.pendingRequestId = 0L;
        this.pendingAppearance = null;

        if (accepted) {
            this.confirmedAppearance = sentAppearance;
            this.statusReasonCode = "";
            this.saveStatus = this.draftAppearance.equals(this.confirmedAppearance)
                    ? SaveStatus.SAVED
                    : SaveStatus.IDLE;
        } else {
            this.saveStatus = SaveStatus.REJECTED;
            this.statusReasonCode = (reasonCode != null && !reasonCode.isEmpty())
                    ? reasonCode
                    : SaveWerewolfAppearancePayload.REASON_INVALID;
        }
        return true;
    }

    /**
     * Advances the in-flight save timeout counter by one client tick.
     *
     * @return true if the save timed out on this tick.
     */
    public boolean tick() {
        if (this.saveStatus != SaveStatus.SAVING) {
            return false;
        }
        this.savingTicks++;
        if (this.savingTicks >= SAVE_TIMEOUT_TICKS) {
            this.savingTicks = 0;
            this.pendingRequestId = 0L;
            this.pendingAppearance = null;
            this.saveStatus = SaveStatus.REJECTED;
            this.statusReasonCode = REASON_TIMEOUT;
            return true;
        }
        return false;
    }
}
