<template>
  <canvas ref="canvasRef" class="spatial-particle-canvas" aria-hidden="true" />
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { themeMode } from '@/utils/theme'

const canvasRef = ref<HTMLCanvasElement | null>(null)
let rafId: number | null = null
let resizeHandler: (() => void) | null = null

interface Particle {
  x: number
  y: number
  vx: number
  vy: number
  r: number
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  if (!ctx) return

  const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  let width = 0
  let height = 0
  let particles: Particle[] = []

  const initParticles = () => {
    const count = width < 768 ? 18 : 34
    particles = Array.from({ length: count }, () => ({
      x: Math.random() * width,
      y: Math.random() * height,
      vx: (Math.random() - 0.5) * 0.28,
      vy: (Math.random() - 0.5) * 0.28,
      r: 1.2 + Math.random() * 1.4,
    }))
  }

  const resize = () => {
    width = window.innerWidth
    height = window.innerHeight
    canvas.width = width
    canvas.height = height
    if (!particles.length) initParticles()
  }

  const drawFrame = () => {
    ctx.clearRect(0, 0, width, height)
    const dark = themeMode.value === 'dark'
    const dotColor = dark ? 'rgba(56, 189, 248, 0.42)' : 'rgba(37, 99, 235, 0.22)'
    const lineRgb = dark ? '56, 189, 248' : '37, 99, 235'
    const maxDist = width < 768 ? 110 : 145

    for (let i = 0; i < particles.length; i++) {
      const p = particles[i]
      if (!reducedMotion) {
        p.x += p.vx
        p.y += p.vy
        if (p.x < 0 || p.x > width) p.vx *= -1
        if (p.y < 0 || p.y > height) p.vy *= -1
      }
      ctx.beginPath()
      ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2)
      ctx.fillStyle = dotColor
      ctx.fill()

      for (let j = i + 1; j < particles.length; j++) {
        const q = particles[j]
        const dx = p.x - q.x
        const dy = p.y - q.y
        const dist = Math.hypot(dx, dy)
        if (dist < maxDist) {
          const alpha = (1 - dist / maxDist) * (dark ? 0.16 : 0.1)
          ctx.beginPath()
          ctx.moveTo(p.x, p.y)
          ctx.lineTo(q.x, q.y)
          ctx.strokeStyle = `rgba(${lineRgb}, ${alpha.toFixed(3)})`
          ctx.lineWidth = 0.8
          ctx.stroke()
        }
      }
    }
  }

  resize()
  drawFrame()

  resizeHandler = () => {
    resize()
    if (reducedMotion) drawFrame()
  }
  window.addEventListener('resize', resizeHandler, { passive: true })

  if (!reducedMotion) {
    let lastTime = 0
    const tick = (now: number) => {
      if (!document.hidden && now - lastTime >= 80) {
        const modalOpen = Boolean(document.querySelector('.el-overlay:not([style*="display: none"])'))
        if (!modalOpen) {
          lastTime = now
          drawFrame()
        }
      }
      rafId = window.requestAnimationFrame(tick)
    }
    rafId = window.requestAnimationFrame(tick)
  }
})

onUnmounted(() => {
  if (rafId !== null) window.cancelAnimationFrame(rafId)
  if (resizeHandler) window.removeEventListener('resize', resizeHandler)
})
</script>

<style scoped>
.spatial-particle-canvas {
  position: fixed;
  inset: 0;
  width: 100vw;
  height: 100vh;
  pointer-events: none;
  z-index: -1;
}
</style>
