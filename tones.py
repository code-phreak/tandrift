"""Generate short original, enveloped chimes without sample dependencies."""
import math, wave, struct
from pathlib import Path

def chime(name, notes, length):
    rate=22050
    with wave.open(str(Path("assets")/(name+".wav")),"wb") as out:
        out.setparams((1,2,rate,0,"NONE",""))
        samples=[]
        for i in range(int(rate*length)):
            value=0
            for start,hz in notes:
                t=i/rate-start
                if t>=0:
                    decay=math.exp(-7*t/(length-start))
                    value+=min(1,t/.006)*decay*(math.sin(math.tau*hz*t)+.16*math.sin(math.tau*hz*2*t))
            samples.append(int(value*6300))
        out.writeframes(struct.pack('<'+'h'*len(samples),*samples))

chime("move",[(0,523.25),(.016,784)],.16)
chime("stop",[(0,196)],.095)
chime("solve",[(0,523.25),(.085,659.25),(.17,784),(.26,1046.5)],.94)
