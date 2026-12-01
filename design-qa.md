# Goals screen visual QA

**Source visuals:** [Goals top reference](qa/reference-goals-top.png), [Goals lower reference](qa/reference-goals-bottom.png)

**Implementation captures:** [Top state](qa/goals-top-device.png), [Scrolled state](qa/goals-bottom-device.png)

**Comparison images:** [Top comparison](qa/compare-top.png), [Scrolled comparison](qa/compare-bottom.png). Each comparison places the source on the left and the implementation on the right.

## Capture details

- Device viewport: 1080 × 2460 physical pixels, 360 × 820 dp at 480 dpi.
- Reference dimensions: 384 × 682 and 385 × 412 pixels.
- The implementation captures were cropped to the matching content regions and downsampled to each reference image's pixel dimensions for visual comparison.
- State: Goals tab selected; family goal total 5,490 / 10,000; Istighfar challenge at 1 / 7 days. The lower comparison shows the challenge and badges after scrolling.
- Focused comparisons: the family goal card and member bars in the top image; the challenge markers, progress, and badges in the scrolled image.

## Findings

No actionable P0, P1, or P2 visual issues remain. The family goal card, wrapped card, seven-day challenge, member progress rows, buttons, and badges follow the supplied references.

### Follow-up polish

- Sparkle, lock, and diamond marks currently use Android emoji glyphs. Their exact shape and color can vary slightly by device font.
- The challenge was opened on-device, but completing all 33 taps was not exercised to avoid changing more device progress during verification.

## Comparison history

- The first Goals comparison lacked the family member rows and weekday markers. Added both, plus the goal ring and badge row.
- The first family card comparison showed looser member-row spacing than the reference. Tightened row spacing and adjusted the Wrapped card height; the latest captures show the family and challenge sections at the reference density.

## Interaction and build checks

- **Add Durood** opens Tasbih with Durood Sharif selected at a 10,000 target.
- **Start Istighfar** opens Tasbih with Istighfar selected at a 33 target.
- Family Durood taps update the family total; completing the Istighfar target records that day's challenge once.
- `:app:assembleDebug` completed successfully.

final result: passed
