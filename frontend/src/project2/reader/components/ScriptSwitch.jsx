import Picker from './Picker.jsx';
import { SCRIPTS, setScript, useScript } from '../lib/script.js';

/** Devanagari | English | Gujarati: the script the verses (chaupai) are shown in. */
export default function ScriptSwitch({ className = '' }) {
  const script = useScript();
  return (
    <Picker
      className={`script-switch ${className}`.trim()}
      label="चौपाई · Chaupai"
      value={script}
      options={SCRIPTS.map((s) => ({ value: s.code, label: s.label }))}
      onChange={setScript}
    />
  );
}
