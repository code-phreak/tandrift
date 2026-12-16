from build import *
classes=P('.tools/tests')
classes.mkdir(exist_ok=True)
run(jdk/('javac'+exe),'-encoding','UTF-8','-d',classes,*['src/'+s+'.java' for s in ['Board','Solver','Generator','Session','Journal']],*P('tests').glob('*.java'))
run(java,'-Xmx512m','-cp',classes,'games.tandrift.puzzle.Verify')
