# Offline rehearsal voices: evaluation (2026-12-28)

No cloud/API keys, accounts, or external speech submissions. All speech must be generated locally, including from arbitrary user scripts. Current Android TTS remains the fallback.

| Engine | Model | Proposed use |
|---|---|---|
| Kokoro | 82M, Apache-2.0 model card, existing Android sherpa-onnx example | First optional fixed-speaker neural pack; test fp32/quantized builds |
| Qwen3-TTS | 1.7B VoiceDesign; 0.6B/1.7B Base for reference-conditioned synthesis; Apache-2.0 model card | Design original synthetic reference voices offline on a workstation, experiment with a smaller local cloning engine (not Kokoro, which has predefined voice embeddings) |
| VoxCPM2 | 2B, Apache-2.0 model card, 30 languages, 48 kHz | Expressive actor dialogue and creative design experiment; not baseline Android |
| VoiceStudio | AGPL-3.0 app; model-specific licences, default OmniVoice non-commercial | Study its mobile voice management and design workflow; do not copy AGPL code or bundle non-commercial weights absent appropriate approval |

Sources:
- https://github.com/QwenLM/Qwen3-TTS (Voice Design then Clone)
- https://huggingface.co/Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign
- https://github.com/OpenBMB/VoxCPM
- https://huggingface.co/openbmb/VoxCPM2
- https://huggingface.co/hexgrad/Kokoro-82M
- https://k2-fsa.github.io/sherpa/onnx/tts/pretrained_models/kokoro.html
- https://github.com/k2-fsa/sherpa-onnx/blob/master/flutter/sherpa_onnx/example/example.md
- https://github.com/sparx1981/VoiceStudio/blob/main/docs/mobile.md
- https://github.com/sparx1981/VoiceStudio/blob/main/README.md

No model is integrated in version 1.3.1. Model licences do not automatically settle rights to generated audio or reference reuse; confirm each model, tokenizer, phonemizer, runtime and output/reference terms before distributing a pack.

## Evaluation gates

Use a fixed test corpus with short interruptions, long paragraphs, numbers, dates, names,
abbreviations, stage directions and multilingual text. Compare by blind listening, pronunciation,
speaker consistency, first-audio latency, synthesis real-time factor, peak RAM, battery, thermal
load and successful cancellation. Test in airplane mode on low/mid/high Android phones and tablets,
including when offline speech recognition is active. Cache generated partner turns locally (keyed by
engine/version, voice, text and speaking settings); invalidate on script edits. For offline and
live conditions, pre-render optional partner audio before rehearsal so that dialogue does not stall.
Fall back to Android voices or displayed text if the neural engine fails. Choose the default
engine based on measured device results, not published desktop GPU benchmarks.

For custom voices, design and validate fixed synthetic references first. Check reference-conditioning
compatibility with the chosen runtime; a WAV reference is not a Kokoro voice preset. Never imply that
a short generated sample can speak arbitrary new text without a compatible synthesis model.
