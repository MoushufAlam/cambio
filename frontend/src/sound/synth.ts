import type { Cue, SoundName } from "./cues";
import { readSound, subscribeSound } from "./settings";

// Every sound is made here from plain tones and noise: no audio files, so nothing to license or download.

type Voice = (audio: AudioContext, out: AudioNode, at: number) => void;

function tone(
  audio: AudioContext,
  out: AudioNode,
  at: number,
  from: number,
  to: number,
  seconds: number,
  loud: number,
  type: OscillatorType = "triangle",
) {
  const source = audio.createOscillator();
  const gain = audio.createGain();
  source.type = type;
  source.frequency.setValueAtTime(from, at);
  source.frequency.exponentialRampToValueAtTime(to, at + seconds);
  gain.gain.setValueAtTime(0.0001, at);
  gain.gain.exponentialRampToValueAtTime(loud, at + 0.012);
  gain.gain.exponentialRampToValueAtTime(0.0001, at + seconds);
  source.connect(gain).connect(out);
  source.start(at);
  source.stop(at + seconds + 0.02);
}

/** A short hiss through a filter: paper, shuffles and flicks. */
function swish(
  audio: AudioContext,
  out: AudioNode,
  at: number,
  seconds: number,
  pitch: number,
  loud: number,
) {
  const buffer = audio.createBuffer(1, Math.ceil(audio.sampleRate * seconds), audio.sampleRate);
  const data = buffer.getChannelData(0);
  for (let i = 0; i < data.length; i++)
    data[i] = (Math.random() * 2 - 1) * (1 - i / data.length) ** 2;
  const source = audio.createBufferSource();
  const filter = audio.createBiquadFilter();
  const gain = audio.createGain();
  source.buffer = buffer;
  filter.type = "bandpass";
  filter.frequency.value = pitch;
  gain.gain.value = loud;
  source.connect(filter).connect(gain).connect(out);
  source.start(at);
}

const notes = (
  audio: AudioContext,
  out: AudioNode,
  at: number,
  list: number[],
  step: number,
  loud: number,
) => list.forEach((note, i) => tone(audio, out, at + i * step, note, note, step * 1.8, loud));

/** A brass-like note: two slightly detuned saws through a filter that opens as it is struck. */
function brass(
  audio: AudioContext,
  out: AudioNode,
  at: number,
  pitch: number,
  seconds: number,
  loud: number,
) {
  const filter = audio.createBiquadFilter();
  const gain = audio.createGain();
  filter.type = "lowpass";
  filter.frequency.setValueAtTime(pitch * 2, at);
  filter.frequency.exponentialRampToValueAtTime(pitch * 7, at + 0.05);
  filter.frequency.exponentialRampToValueAtTime(pitch * 3, at + seconds);
  gain.gain.setValueAtTime(0.0001, at);
  gain.gain.exponentialRampToValueAtTime(loud, at + 0.02);
  gain.gain.setValueAtTime(loud, at + seconds * 0.6);
  gain.gain.exponentialRampToValueAtTime(0.0001, at + seconds);
  filter.connect(gain).connect(out);
  for (const detune of [-8, 8]) {
    const source = audio.createOscillator();
    source.type = "sawtooth";
    source.frequency.value = pitch;
    source.detune.value = detune;
    source.connect(filter);
    source.start(at);
    source.stop(at + seconds + 0.02);
  }
}

/** "Cam-bi-o!": three quick stabs, then a held chord with a drum hit, a cymbal and a sparkle. */
const fanfare: Voice = (a, o, t) => {
  [0, 0.13, 0.26].forEach((wait) => {
    brass(a, o, t + wait, 392, 0.11, 0.22);
    brass(a, o, t + wait, 196, 0.11, 0.18);
  });
  const hit = t + 0.42;
  [130.8, 523.3, 659.3, 784, 1046.5].forEach((pitch) => brass(a, o, hit, pitch, 1.1, 0.13));
  tone(a, o, hit, 160, 45, 0.35, 0.8, "sine");
  swish(a, o, hit, 0.9, 6500, 0.35);
  notes(a, o, hit + 0.12, [1568, 2093, 2637, 3136], 0.07, 0.12);
};

/** The leaderboard after a round: a short rising phrase and a chord. About 2 seconds. */
const roundTune: Voice = (a, o, t) => {
  notes(a, o, t, [523, 659, 784, 659], 0.16, 0.3);
  const end = t + 0.68;
  [261.6, 523.3, 659.3, 784].forEach((pitch) => brass(a, o, end, pitch, 0.9, 0.1));
  tone(a, o, end, 150, 50, 0.3, 0.5, "sine");
};

/** The end of the game: a march of about 4 seconds with bass, drums and a long last chord. */
const victoryTune: Voice = (a, o, t) => {
  const beat = 0.19;
  // [beats from the start, pitch, beats long]
  const melody = [
    [0, 523, 1],
    [1, 523, 1],
    [2, 523, 1],
    [3, 659, 2],
    [5, 587, 1],
    [6, 659, 1],
    [7, 784, 3],
    [10, 698, 1],
    [11, 784, 1],
    [12, 880, 2],
    [14, 988, 1],
  ];
  for (const [at, pitch, long] of melody)
    brass(a, o, t + at * beat, pitch, long * beat * 0.95, 0.2);
  [131, 131, 175, 175, 196, 196, 175, 196].forEach((pitch, i) => {
    brass(a, o, t + i * beat * 2, pitch, beat * 1.4, 0.14);
    tone(a, o, t + i * beat * 2, 150, 50, 0.18, 0.5, "sine");
    swish(a, o, t + (i * 2 + 1) * beat, 0.08, 4000, 0.3);
  });
  const end = t + 16 * beat;
  [130.8, 523.3, 659.3, 784, 1046.5].forEach((pitch) => brass(a, o, end, pitch, 1.6, 0.12));
  tone(a, o, end, 160, 40, 0.5, 0.8, "sine");
  swish(a, o, end, 1.4, 6500, 0.35);
  notes(a, o, end + 0.15, [1568, 2093, 2637, 3136, 4186], 0.08, 0.1);
};

const VOICES: Record<SoundName, Voice> = {
  deal: (a, o, t) => swish(a, o, t, 0.07, 3200, 0.5),
  draw: (a, o, t) => {
    swish(a, o, t, 0.16, 2200, 0.55);
    tone(a, o, t, 320, 520, 0.12, 0.15);
  },
  place: (a, o, t) => {
    tone(a, o, t, 190, 90, 0.11, 0.5, "sine");
    swish(a, o, t, 0.05, 1500, 0.35);
  },
  swap: (a, o, t) => swish(a, o, t, 0.2, 1700, 0.5),
  stack: (a, o, t) => {
    tone(a, o, t, 520, 1040, 0.09, 0.45, "square");
    tone(a, o, t + 0.07, 780, 1560, 0.12, 0.35, "square");
  },
  wrong: (a, o, t) => {
    tone(a, o, t, 220, 110, 0.22, 0.5, "sawtooth");
    tone(a, o, t + 0.14, 180, 80, 0.3, 0.45, "sawtooth");
  },
  penalty: (a, o, t) => tone(a, o, t, 400, 150, 0.28, 0.35),
  power: (a, o, t) => notes(a, o, t, [523, 659, 988], 0.06, 0.25),
  look: (a, o, t) => tone(a, o, t, 900, 1500, 0.16, 0.2, "sine"),
  shuffle: (a, o, t) =>
    [0, 1, 2, 3, 4, 5].forEach((i) => swish(a, o, t + i * 0.06, 0.08, 1800 + i * 250, 0.45)),
  turn: (a, o, t) => notes(a, o, t, [880, 1320], 0.11, 0.3),
  skip: (a, o, t) => tone(a, o, t, 600, 300, 0.14, 0.25),
  // The clock: a dry wooden click, then a sharper double one.
  tick: (a, o, t) => {
    tone(a, o, t, 1250, 900, 0.05, 0.45, "square");
    swish(a, o, t, 0.03, 4200, 0.3);
  },
  hurry: (a, o, t) => {
    tone(a, o, t, 1800, 1500, 0.07, 0.55, "square");
    tone(a, o, t + 0.14, 1800, 1500, 0.07, 0.4, "square");
  },
  cambio: fanfare,
  out: (a, o, t) => notes(a, o, t, [784, 988, 1175, 1568], 0.07, 0.4),
  round: roundTune,
  win: victoryTune,
};

let audio: AudioContext | null = null;
let master: GainNode | null = null;
let awake: GainNode | null = null;
const lastPlayed = new Map<SoundName, number>();

/** How far ahead a sound is scheduled, so its start is not cut off. */
const LEAD = 0.06;
/** Far too quiet to hear, but not silence: speakers and headsets stay on. */
const HUM = 0.0002;

const hum = () => (readSound().on && readSound().volume > 0 ? HUM : 0);

/**
 * Many speakers, Bluetooth ones above all, switch off after a moment of silence and swallow the next short
 * sound. A faint endless noise keeps them on while sound is wanted.
 */
function keepOutputAwake(context: AudioContext) {
  const buffer = context.createBuffer(1, context.sampleRate, context.sampleRate);
  const data = buffer.getChannelData(0);
  for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1;
  const source = context.createBufferSource();
  source.buffer = buffer;
  source.loop = true;
  awake = context.createGain();
  awake.gain.value = hum();
  source.connect(awake).connect(context.destination);
  source.start();
  subscribeSound(() => {
    if (awake) awake.gain.value = hum();
  });
}

function open() {
  if (audio || typeof window.AudioContext !== "function") return;
  audio = new window.AudioContext();
  master = audio.createGain();
  // Keeps a full chord from crackling.
  const limiter = audio.createDynamicsCompressor();
  master.connect(limiter).connect(audio.destination);
  keepOutputAwake(audio);
}

/**
 * Browsers allow sound only after the player has touched the page; until then this stays silent and creates
 * nothing. Call it once on any page that may play.
 */
export function wakeSoundOnFirstTouch(): () => void {
  const wake = () => {
    open();
    if (audio && audio.state !== "running") void audio.resume();
  };
  window.addEventListener("pointerdown", wake);
  window.addEventListener("keydown", wake);
  return () => {
    window.removeEventListener("pointerdown", wake);
    window.removeEventListener("keydown", wake);
  };
}

function schedule(context: AudioContext, out: GainNode, cues: Cue[]) {
  out.gain.value = readSound().volume * 0.6;
  for (const { name, wait } of cues) {
    const at = context.currentTime + wait + LEAD;
    // Several tables in one window (the sandbox) hear the same move: play it once.
    if (Math.abs((lastPlayed.get(name) ?? -1) - at) < 0.04) continue;
    lastPlayed.set(name, at);
    VOICES[name](context, out, at);
  }
}

export function playCues(cues: Cue[]): void {
  const { on, volume } = readSound();
  const context = audio;
  const out = master;
  if (!context || !out || !on || volume === 0 || document.hidden) return;
  if (context.state === "running") schedule(context, out, cues);
  // A paused clock stands still: wait for it, or the sounds pile up on one instant and are lost.
  else void context.resume().then(() => schedule(context, out, cues));
}
