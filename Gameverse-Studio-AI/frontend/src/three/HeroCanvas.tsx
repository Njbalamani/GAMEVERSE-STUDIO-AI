import { useRef } from 'react'
import { Canvas, useFrame } from '@react-three/fiber'
import { Float, OrbitControls, Stars } from '@react-three/drei'
import * as THREE from 'three'

function Monolith({ accent }: { accent: string }) {
  const group = useRef<THREE.Group>(null)
  useFrame((state, delta) => {
    if (!group.current) return
    group.current.rotation.y += delta * 0.12
    group.current.rotation.x = Math.sin(state.clock.elapsedTime * 0.25) * 0.12
    group.current.position.y = Math.sin(state.clock.elapsedTime * 0.6) * 0.14
  })
  return <group ref={group}>
    <mesh>
      <torusKnotGeometry args={[1.55, 0.32, 180, 24, 2, 3]} />
      <meshStandardMaterial color={accent} emissive={accent} emissiveIntensity={0.55} metalness={0.7} roughness={0.18} />
    </mesh>
    <mesh scale={2.7}>
      <icosahedronGeometry args={[1, 1]} />
      <meshBasicMaterial color="#22d3ee" wireframe transparent opacity={0.09} />
    </mesh>
  </group>
}

export function HeroCanvas({ accent = '#7c5cff', interactive = false }: { accent?: string; interactive?: boolean }) {
  return <Canvas camera={{ position: [0, 0, 7], fov: 45 }} dpr={[1, 1.7]} gl={{ antialias: true, alpha: true }}>
    <ambientLight intensity={0.6} />
    <pointLight position={[4, 4, 5]} intensity={45} color={accent} />
    <pointLight position={[-5, -2, 3]} intensity={25} color="#22d3ee" />
    <Stars radius={60} depth={30} count={900} factor={3} saturation={0} fade speed={0.5} />
    <Float speed={1.2} rotationIntensity={0.3} floatIntensity={0.4}>
      <Monolith accent={accent} />
    </Float>
    {interactive && <OrbitControls enablePan={false} enableZoom={false} minPolarAngle={Math.PI / 3} maxPolarAngle={Math.PI / 1.6} />}
  </Canvas>
}
